package TSE.empadronamiento.integration;

import TSE.empadronamiento.core.port.out.SagaRepository;
import TSE.empadronamiento.domain.Cui;
import TSE.empadronamiento.domain.RegistrationSaga;
import TSE.empadronamiento.infrastructure.saga.SagaRecovery;
import TSE.empadronamiento.platform.messaging.MessagingTopology;
import TSE.empadronamiento.support.FakeMonolith;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** SAGA completa con PostgreSQL y RabbitMQ reales y un monolito simulado que falla a voluntad. */
@Testcontainers
@ActiveProfiles("demo")
@AutoConfigureMockMvc
@SpringBootTest(properties = {"messaging.outbox.enabled=true", "messaging.outbox.poll-ms=300",
        "spring.rabbitmq.listener.simple.auto-startup=true", "clients.seats.read-timeout=800ms",
        "clients.citizens.read-timeout=800ms", "resilience.retry-initial-wait=20ms",
        "resilience.open-duration=1s", "saga.max-wait=10s", "saga.recovery.stalled-after=0s",
        "saga.recovery.interval-ms=3600000"})
class RegistrationSagaIntegrationTest {
    private static final UUID ELECTION = UUID.fromString("70000000-0000-0000-0000-000000000002");
    private static final FakeMonolith MONOLITH = new FakeMonolith();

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
        registry.add("spring.cloud.discovery.client.simple.instances.monolito-electoral[0].uri", MONOLITH::url);
    }

    @TestConfiguration
    static class ProbeQueue {
        @Bean
        Declarables probe() {
            return MessagingTopology.consumerQueue("prueba.sonda", "empadronamiento.confirmado");
        }
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcClient jdbc;
    @Autowired RabbitTemplate rabbit;
    @Autowired SagaRepository sagas;
    @Autowired SagaRecovery recovery;
    @Autowired CircuitBreakerRegistry circuits;

    @AfterAll
    static void stopMonolith() {
        MONOLITH.close();
    }

    @BeforeEach
    void healthySystem() {
        MONOLITH.reset();
        circuits.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
        jdbc.sql("delete from registration.voter_registration where election_id = :id").param("id", ELECTION).update();
        jdbc.sql("delete from registration.saga").update();
        while (rabbit.receive("prueba.sonda") != null) {
            // Vacía los eventos de la prueba anterior.
        }
    }

    @Test
    void successfulSagaRegistersTheCitizenAndPublishesTheEvent() throws Exception {
        register("2000000000001").andExpect(status().isCreated())
                .andExpect(jsonPath("$.tableCode").value("T21"))
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/registration/me")));

        assertThat(sagaState("2000000000001")).isEqualTo("COMPLETADA");
        assertThat(MONOLITH.reserved()).hasSize(1);
        assertThat(MONOLITH.lastAuthorization).startsWith("Bearer ");
        Message event = rabbit.receive("prueba.sonda", 10_000);
        assertThat(event).isNotNull();
        assertThat(new String(event.getBody())).contains("EmpadronamientoConfirmado", "persona@demo.gt");
        assertThat((String) event.getMessageProperties().getHeader("X-Trace-Id")).isEqualTo(MONOLITH.lastTraceId);

        mvc.perform(get("/elections/{id}/registration/me", ELECTION).with(user("2000000000001").roles("CITIZEN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.centerCode").value("C21"));
        register("2000000000001").andExpect(status().isConflict());
        assertThat(MONOLITH.reserved()).hasSize(1);
    }

    @Test
    void failureWritingTheRollReleasesTheSeat() throws Exception {
        register("2000000000099").andExpect(status().isServiceUnavailable())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.sagaState").value("COMPENSADA"))
                .andExpect(jsonPath("$.failureCode").value("REGISTRO_FALLIDO"));

        assertThat(MONOLITH.reserved()).isEmpty();
        assertThat(registrations()).isZero();
        assertThat(rabbit.receive("prueba.sonda", 500)).isNull();
    }

    @Test
    void uncertainReservationIsAlwaysReleased() throws Exception {
        MONOLITH.reservations = FakeMonolith.Mode.SLOW;

        register("2000000000002").andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.sagaState").value("COMPENSADA"));

        assertThat(MONOLITH.calls("PUT")).isEqualTo(3);
        assertThat(MONOLITH.reserved()).isEmpty();
        assertThat(registrations()).isZero();
    }

    @Test
    void rejectionAfterAnUnansweredAttemptAlsoReleases() throws Exception {
        MONOLITH.reservations = FakeMonolith.Mode.SLOW_THEN_FULL;

        register("2000000000011").andExpect(status().isConflict())
                .andExpect(jsonPath("$.failureCode").value("SIN_CUPO"))
                .andExpect(jsonPath("$.sagaState").value("COMPENSADA"));

        assertThat(MONOLITH.reserved()).isEmpty();
    }

    @Test
    void unexpectedRejectionIsNotReportedAsMissingSeats() throws Exception {
        MONOLITH.citizens = FakeMonolith.Mode.FORBIDDEN;
        register("2000000000012").andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.sagaState").value("FALLIDA"));
    }

    @Test
    void pendingReleaseIsFinishedByTheRecoveryProcess() throws Exception {
        MONOLITH.releases = FakeMonolith.Mode.UNAVAILABLE;
        register("2000000000099").andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.sagaState").value("COMPENSANDO"));
        assertThat(MONOLITH.reserved()).hasSize(1);

        MONOLITH.releases = FakeMonolith.Mode.OK;
        circuits.getAllCircuitBreakers().forEach(CircuitBreaker::reset);
        recovery.recoverStalled();

        assertThat(MONOLITH.reserved()).isEmpty();
        assertThat(sagaState("2000000000099")).isEqualTo("COMPENSADA");
    }

    @Test
    void sagaInterruptedByACrashIsClosedWithoutKeepingTheSeat() {
        RegistrationSaga abandoned = RegistrationSaga.start(ELECTION, new Cui("2000000000003"), Instant.now());
        sagas.add(abandoned);
        abandoned.citizenValidated(new TSE.empadronamiento.domain.MunicipalityCode("0101"), "a@b.gt", Instant.now());
        sagas.update(abandoned);
        MONOLITH.reserved().add(abandoned.id().toString());

        recovery.recoverStalled();

        assertThat(sagaState("2000000000003")).isEqualTo("COMPENSADA");
        assertThat(MONOLITH.reserved()).isEmpty();
    }

    @Test
    void businessRejectionsAreNotRetried() throws Exception {
        MONOLITH.reservations = FakeMonolith.Mode.FULL;
        register("2000000000004").andExpect(status().isConflict())
                .andExpect(jsonPath("$.sagaState").value("FALLIDA"))
                .andExpect(jsonPath("$.failureCode").value("SIN_CUPO"));
        assertThat(MONOLITH.calls("PUT")).isEqualTo(1);
        assertThat(MONOLITH.calls("DELETE")).isZero();

        MONOLITH.birthDate = "2020-01-01";
        register("2000000000005").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.failureCode").value("NO_ELEGIBLE"));
        assertThat(MONOLITH.calls("PUT")).isEqualTo(1);
    }

    @Test
    void openCircuitAnswersWithoutCallingAndRecovers() throws Exception {
        MONOLITH.citizens = FakeMonolith.Mode.UNAVAILABLE;
        register("2000000000006").andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.sagaState").value("FALLIDA"));
        assertThat(MONOLITH.calls("CITIZEN")).isEqualTo(3);
        register("2000000000006").andExpect(status().isServiceUnavailable());
        long callsWhenOpened = MONOLITH.calls("CITIZEN");

        register("2000000000006").andExpect(status().isServiceUnavailable())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail", org.hamcrest.Matchers.containsString("circuito")));
        assertThat(MONOLITH.calls("CITIZEN")).isEqualTo(callsWhenOpened);
        mvc.perform(get("/actuator/circuits").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.name=='monolito-renap')].state").value("OPEN"))
                .andExpect(jsonPath("$[?(@.name=='monolito-mesas')].state").value("CLOSED"));

        MONOLITH.citizens = FakeMonolith.Mode.OK;
        waitUntil(() -> circuits.circuitBreaker("monolito-renap").getState() == CircuitBreaker.State.HALF_OPEN);
        register("2000000000006").andExpect(status().isCreated());
    }

    @Test
    void simultaneousRequestsOfOneCitizenShareASingleSaga() throws Exception {
        // Hilos propios: el cliente HTTP del JDK usa el pool común y la prueba no debe ocuparlo.
        try (var citizens = Executors.newFixedThreadPool(6)) {
            var requests = IntStream.range(0, 6).mapToObj(i -> citizens.submit(
                    () -> register("2000000000007").andReturn().getResponse().getStatus())).toList();
            List<Integer> statuses = new ArrayList<>();
            for (var request : requests) {
                statuses.add(request.get(20, TimeUnit.SECONDS));
            }
            assertThat(statuses).contains(201).allMatch(status -> status == 201 || status == 409);
        }

        assertThat(registrations()).isEqualTo(1);
        assertThat(MONOLITH.reserved()).hasSize(1);
    }

    @Test
    void sagasAreVisibleOnlyToTheirOwnerAndTheAdministrator() throws Exception {
        register("2000000000008").andExpect(status().isCreated());
        String id = jdbc.sql("select id from registration.saga").query(UUID.class).single().toString();

        mvc.perform(get("/registration-sagas/{id}", id).with(user("2000000000008").roles("CITIZEN")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.steps.length()").value(5));
        mvc.perform(get("/registration-sagas/{id}", id).with(user("2000000000009").roles("CITIZEN")))
                .andExpect(status().isNotFound());
        mvc.perform(get("/registration-sagas").param("cui", "2000000000008")
                        .with(user("2000000000009").roles("CITIZEN")))
                .andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/registration-sagas").param("state", "COMPLETADA").with(user("admin").roles("ADMIN")))
                .andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/registration-sagas").param("size", "0").with(user("admin").roles("ADMIN")))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/registration-sagas/{id}", id)).andExpect(status().isUnauthorized());
        mvc.perform(get("/registration-sagas/{id}", id).with(user("votacion-service").roles("SERVICE")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/internal/elections/{e}/registrations/{cui}", ELECTION, "2000000000008")
                        .with(user("votacion-service").roles("SERVICE")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.municipalityCode").value("0101"));
        mvc.perform(get("/internal/elections/{e}/registrations/{cui}", ELECTION, "2000000000008")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void duplicatedScheduledElectionIsImportedOnce() throws Exception {
        UUID election = UUID.randomUUID();
        UUID event = UUID.randomUUID();
        Message message = MessageBuilder.withBody("""
                {"eventId":"%s","type":"EleccionProgramada","version":1,"occurredAt":"2026-12-26T12:00:00Z",
                 "producer":"monolito-electoral","data":{"electionId":"%s","code":"E9","name":"Nueva",
                 "registrationDeadline":"2020-01-01T00:00:00Z","votingStart":"2020-02-01T00:00:00Z",
                 "votingEnd":"2020-02-02T00:00:00Z","municipalities":[],"ballot":[]}}"""
                .formatted(event, election).getBytes()).setContentType("application/json").build();
        rabbit.send(MessagingTopology.EXCHANGE, "eleccion.programada", message);
        rabbit.send(MessagingTopology.EXCHANGE, "eleccion.programada", message);

        waitUntil(() -> jdbc.sql("select count(*) from registration.election where id = :id").param("id", election)
                .query(Long.class).single() == 1);
        assertThat(jdbc.sql("select count(*) from messaging.processed_event where event_id = :id").param("id", event)
                .query(Long.class).single()).isEqualTo(1);
        mvc.perform(post("/elections/{id}/registration", election).with(user("2000000000010").roles("CITIZEN")))
                .andExpect(status().isConflict());
        mvc.perform(post("/elections/{id}/registration", UUID.randomUUID())
                .with(user("2000000000010").roles("CITIZEN"))).andExpect(status().isNotFound());
    }

    private ResultActions register(String cui) throws Exception {
        return mvc.perform(post("/elections/{id}/registration", ELECTION).with(user(cui).roles("CITIZEN")));
    }

    private String sagaState(String cui) {
        return jdbc.sql("select state from registration.saga where citizen_cui = :cui").param("cui", cui)
                .query(String.class).single();
    }

    private long registrations() {
        return jdbc.sql("select count(*) from registration.voter_registration where election_id = :id")
                .param("id", ELECTION).query(Long.class).single();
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
