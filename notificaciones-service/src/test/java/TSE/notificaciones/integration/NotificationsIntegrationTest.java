package TSE.notificaciones.integration;

import TSE.notificaciones.core.port.out.MailSender;
import TSE.notificaciones.platform.messaging.MessagingTopology;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Del evento al correo con PostgreSQL y RabbitMQ reales y un servidor de correo que falla a voluntad. */
@Testcontainers
@ActiveProfiles("demo")
@AutoConfigureMockMvc
@SpringBootTest(properties = {"spring.rabbitmq.listener.simple.auto-startup=true",
        "notifications.dispatch-interval-ms=100", "notifications.initial-backoff=20ms",
        "notifications.max-attempts=3", "spring.rabbitmq.listener.simple.retry.initial-interval=20ms",
        "spring.rabbitmq.listener.simple.retry.max-retries=1"})
class NotificationsIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17");
    @Container
    static final RabbitMQContainer RABBIT =
            new RabbitMQContainer(DockerImageName.parse("rabbitmq:4-management"));

    @DynamicPropertySource
    static void infrastructure(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.rabbitmq.host", RABBIT::getHost);
        registry.add("spring.rabbitmq.port", RABBIT::getAmqpPort);
    }

    static final class FakeMail implements MailSender {
        final List<String> sent = new CopyOnWriteArrayList<>();
        volatile int failuresLeft;

        @Override
        public synchronized void send(String recipient, String subject, String body) {
            if (failuresLeft > 0) {
                failuresLeft--;
                throw new IllegalStateException("Servidor de correo no disponible");
            }
            sent.add(recipient + "|" + subject + "|" + body);
        }
    }

    @TestConfiguration
    static class MailConfiguration {
        @Bean
        @Primary
        FakeMail fakeMail() {
            return new FakeMail();
        }
    }

    @Autowired MockMvc mvc;
    @Autowired RabbitTemplate rabbit;
    @Autowired JdbcClient jdbc;
    @Autowired FakeMail mail;
    @Value("${security.jwt.secret}") String userSecret;
    @Value("${security.service-jwt.secret}") String serviceSecret;

    @BeforeEach
    void workingMailServer() {
        mail.failuresLeft = 0;
        waitUntil(() -> count("status = 'PENDIENTE'") == 0);
        mail.sent.clear();
    }

    @Test
    void duplicatedEventSendsOneMailAndKeepsOneRecord() {
        UUID eventId = UUID.randomUUID();
        for (int i = 0; i < 3; i++) {
            publishRegistration(eventId, "uno@demo.gt");
        }
        UUID later = UUID.randomUUID();
        publishRegistration(later, "dos@demo.gt");

        // La cola es ordenada: cuando sale el último, los duplicados ya se procesaron.
        waitUntil(() -> count("event_id = '" + later + "' and status = 'ENVIADA'") == 1);
        assertThat(mail.sent).filteredOn(text -> text.startsWith("uno@demo.gt")).singleElement().asString()
                .contains("Empadronamiento confirmado", "Centro: C21, Mesa: T21");
        assertThat(count("event_id = '" + eventId + "' and status = 'ENVIADA' and attempts = 1")).isEqualTo(1);
    }

    @Test
    void reviewsAreExplainedToTheRepresentative() {
        UUID eventId = UUID.randomUUID();
        publish("tramite.revision-resuelta", "RevisionResuelta", eventId, """
                {"process":"PARTIDO","requestId":"%s","electionId":"%s","requestName":"Partido Demo",
                 "previousStatus":"PENDIENTE","newStatus":"OBSERVADO","reason":"Falta firma",
                 "recipient":"rep@demo.gt"}""".formatted(UUID.randomUUID(), UUID.randomUUID()));

        waitUntil(() -> count("event_id = '" + eventId + "' and status = 'ENVIADA' and process = 'PARTIDO'") == 1);
        assertThat(mail.sent).containsExactly("rep@demo.gt|Resultado de revisión de partido Partido Demo|"
                + "El partido Partido Demo cambió de PENDIENTE a OBSERVADO. Motivo: Falta firma");
    }

    @Test
    void failedMailIsRetriedUntilItRecovers() {
        mail.failuresLeft = 2;
        UUID eventId = UUID.randomUUID();
        publishRegistration(eventId, "tres@demo.gt");

        waitUntil(() -> count("event_id = '" + eventId + "' and status = 'ENVIADA' and attempts = 3") == 1);
        assertThat(mail.sent).hasSize(1);
    }

    @Test
    void failedMailIsAbandonedAfterItsLastAttempt() throws Exception {
        mail.failuresLeft = 3;
        UUID eventId = UUID.randomUUID();
        publishRegistration(eventId, "cuatro@demo.gt");

        waitUntil(() -> count("event_id = '" + eventId + "' and status = 'FALLIDA' and attempts = 3") == 1);
        assertThat(mail.sent).isEmpty();
        mvc.perform(get("/notifications").param("status", "FALLIDA").param("process", "EMPADRONAMIENTO")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].eventId").value(eventId.toString()))
                .andExpect(jsonPath("$.content[0].error").value("Servidor de correo no disponible"));
    }

    @Test
    void attemptInterruptedByACrashIsTakenAgainWhenItsLeaseExpires() {
        UUID id = UUID.randomUUID();
        jdbc.sql("""
                        insert into notifications.notification (id, event_id, recipient, process, subject, body, status,
                            attempts, created_at, next_attempt_at)
                        values (:id, :id, 'cinco@demo.gt', 'PARTIDO', 'Asunto', 'Cuerpo', 'PENDIENTE', 1, now(),
                            now() + interval '1 second')""").param("id", id).update();
        assertThat(mail.sent).isEmpty();
        waitUntil(() -> count("id = '" + id + "' and status = 'ENVIADA' and attempts = 2") == 1);
    }

    @Test
    void unknownEventEndsInTheDeadLetterQueue() {
        UUID eventId = UUID.randomUUID();
        publish("empadronamiento.confirmado", "EventoDesconocido", eventId, "{}");

        assertThat(rabbit.receive("notificaciones.tramites.dlq", 10_000)).isNotNull();
        assertThat(count("event_id = '" + eventId + "'")).isZero();
    }

    @Test
    void onlyTheAdministratorSeesNotifications() throws Exception {
        mvc.perform(get("/notifications")).andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.traceId").exists());
        for (String role : List.of("CITIZEN", "REVIEWER")) {
            mvc.perform(get("/notifications").header("Authorization", token(userSecret, role)))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(get("/notifications").header("Authorization", token(serviceSecret, "SERVICE")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/notifications").param("size", "2").header("Authorization", token(userSecret, "ADMIN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content.length()").value(2));
        for (String[] invalid : new String[][]{{"size", "0"}, {"page", "-1"}, {"status", "OTRO"}}) {
            mvc.perform(get("/notifications").param(invalid[0], invalid[1])
                            .header("Authorization", token(userSecret, "ADMIN")))
                    .andExpect(status().isBadRequest());
        }
    }

    private static String token(String secret, String role) {
        Instant now = Instant.now();
        return "Bearer " + Jwts.builder().subject("prueba").claim("role", role)
                .audience().add("notificaciones-service").and()
                .issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).compact();
    }

    private void publishRegistration(UUID eventId, String email) {
        publish("empadronamiento.confirmado", "EmpadronamientoConfirmado", eventId, """
                {"registrationId":"%s","electionId":"%s","electionName":"Elecciones Demo",
                 "citizenCui":"2000000000001","email":"%s","tableId":"%s","tableCode":"T21","centerId":"%s",
                 "centerCode":"C21","departmentCode":"01","municipalityCode":"0101",
                 "registeredAt":"2026-12-26T12:00:00Z"}""".formatted(UUID.randomUUID(), UUID.randomUUID(), email,
                UUID.randomUUID(), UUID.randomUUID()));
    }

    private void publish(String routingKey, String type, UUID eventId, String data) {
        String body = """
                {"eventId":"%s","type":"%s","version":1,"occurredAt":"2026-12-26T12:00:00Z","producer":"prueba",
                 "data":%s}""".formatted(eventId, type, data);
        rabbit.send(MessagingTopology.EXCHANGE, routingKey,
                MessageBuilder.withBody(body.getBytes(StandardCharsets.UTF_8)).setContentType("application/json")
                        .setHeader("X-Trace-Id", "traza-prueba-1").build());
    }

    private long count(String condition) {
        return jdbc.sql("select count(*) from notifications.notification where " + condition)
                .query(Long.class).single();
    }

    private static void waitUntil(BooleanSupplier condition) {
        long limit = System.nanoTime() + Duration.ofSeconds(15).toNanos();
        while (!condition.getAsBoolean()) {
            assertThat(System.nanoTime()).as("condition not met in time").isLessThan(limit);
            try {
                Thread.sleep(50);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
