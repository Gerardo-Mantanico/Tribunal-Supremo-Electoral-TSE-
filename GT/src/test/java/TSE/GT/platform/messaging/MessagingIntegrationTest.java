package TSE.GT.platform.messaging;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.amqp.core.Declarables;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import static org.assertj.core.api.Assertions.assertThat;

/** Publicación después de confirmar, consumo idempotente y cola de fallidos contra un RabbitMQ real. */
@Testcontainers
@SpringBootTest(properties = {"files.storage.type=local", "spring.rabbitmq.listener.simple.auto-startup=true",
        "messaging.outbox.enabled=true", "messaging.outbox.poll-ms=300",
        "spring.rabbitmq.listener.simple.retry.initial-interval=50ms",
        "spring.rabbitmq.listener.simple.retry.max-retries=2"})
class MessagingIntegrationTest {
    private static final EventType EVENT = new EventType("EventoDePrueba", 1, "prueba.evento");
    private static final String RESULTS_KEY = "resultados.definitivos-publicados";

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

    @TestConfiguration
    static class ProbeQueue {
        @Bean
        Declarables probe() {
            return MessagingTopology.consumerQueue("prueba.sonda", EVENT.routingKey());
        }
    }

    @Autowired EventPublisher events;
    @Autowired PlatformTransactionManager transactionManager;
    @Autowired RabbitTemplate rabbit;
    @Autowired JdbcClient jdbc;

    @Test
    void eventsAreSentOnlyWhenTheTransactionCommits() {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);
        transaction.executeWithoutResult(status -> {
            events.publish(EVENT, Map.of("n", 1));
            status.setRollbackOnly();
        });
        transaction.executeWithoutResult(status -> events.publish(EVENT, Map.of("n", 2)));

        Message received = rabbit.receive("prueba.sonda", 10_000);
        assertThat(received).isNotNull();
        assertThat(new String(received.getBody())).contains("\"n\":2").contains("\"version\":1");
        assertThat(received.getMessageProperties().getHeaders()).containsKey("X-Trace-Id");
        assertThat(rabbit.receive("prueba.sonda", 500)).isNull();
        waitUntil(() -> count("select count(*) from messaging.outbox_event where type = 'EventoDePrueba' "
                + "and published_at is not null") == 1);
    }

    @Test
    void duplicatedEventIsAppliedOnce() {
        UUID election = closedElection();
        UUID eventId = UUID.randomUUID();

        rabbit.send(MessagingTopology.EXCHANGE, RESULTS_KEY, finalResults(eventId, election));
        rabbit.send(MessagingTopology.EXCHANGE, RESULTS_KEY, finalResults(eventId, election));

        waitUntil(() -> "PUBLICADA".equals(stateOf(election)));
        assertThat(jdbc.sql("select count(*) from messaging.processed_event where event_id = :id")
                .param("id", eventId).query(Long.class).single()).isEqualTo(1);
        assertThat(jdbc.sql("select version from elections.election where id = :id").param("id", election)
                .query(Long.class).single()).isEqualTo(1);
    }

    @Test
    void eventThatAlwaysFailsEndsInTheDeadLetterQueue() {
        UUID eventId = UUID.randomUUID();
        rabbit.send(MessagingTopology.EXCHANGE, RESULTS_KEY, finalResults(eventId, UUID.randomUUID()));

        Message dead = rabbit.receive("monolito.resultados.dlq", 15_000);

        assertThat(dead).isNotNull();
        assertThat(new String(dead.getBody())).contains(eventId.toString());
        assertThat(jdbc.sql("select count(*) from messaging.processed_event where event_id = :id")
                .param("id", eventId).query(Long.class).single()).isZero();
    }

    private static Message finalResults(UUID eventId, UUID electionId) {
        String body = """
                {"eventId":"%s","type":"ResultadosDefinitivosPublicados","version":1,
                 "occurredAt":"2026-11-15T23:00:00Z","producer":"votacion-service",
                 "data":{"electionId":"%s","publishedAt":"2026-11-15T23:00:00Z","campoNuevo":true}}"""
                .formatted(eventId, electionId);
        return MessageBuilder.withBody(body.getBytes()).setContentType("application/json").build();
    }

    private UUID closedElection() {
        UUID id = UUID.randomUUID();
        jdbc.sql("""
                        insert into elections.election (id, code, name, party_deadline, candidacy_deadline,
                            registration_deadline, voting_start, voting_end, state, version)
                        values (:id, 'MSG-1', 'Prueba', '2026-10-01', '2026-10-15', '2026-10-31', '2026-11-15',
                            '2026-11-16', 'CERRADA', 0)""").param("id", id).update();
        return id;
    }

    private String stateOf(UUID election) {
        return jdbc.sql("select state from elections.election where id = :id").param("id", election)
                .query(String.class).single();
    }

    private long count(String sql) {
        return jdbc.sql(sql).query(Long.class).single();
    }

    private static void waitUntil(BooleanSupplier condition) {
        long limit = System.nanoTime() + Duration.ofSeconds(15).toNanos();
        while (!condition.getAsBoolean()) {
            assertThat(System.nanoTime()).as("condition not met in time").isLessThan(limit);
            try {
                Thread.sleep(100);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }
    }
}
