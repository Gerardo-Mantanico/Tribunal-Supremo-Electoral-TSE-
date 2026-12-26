package TSE.empadronamiento.platform.messaging;

import TSE.empadronamiento.platform.shared.trace.TraceContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.json.JsonMapper;

import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

/**
 * Guarda el evento en {@code messaging.outbox_event} dentro de la transacción de negocio y lo envía al
 * confirmarse. Si el servicio cae entre la confirmación y el envío, {@link OutboxDispatcher} lo reintenta.
 */
@Component
public class OutboxEventPublisher implements EventPublisher {
    private final JdbcClient jdbc;
    private final JsonMapper json;
    private final Clock clock;
    private final OutboxDispatcher dispatcher;
    private final String producer;

    public OutboxEventPublisher(JdbcClient jdbc, JsonMapper json, Clock clock, OutboxDispatcher dispatcher,
                                @Value("${spring.application.name}") String producer) {
        this.jdbc = jdbc;
        this.json = json;
        this.clock = clock;
        this.dispatcher = dispatcher;
        this.producer = producer;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void publish(EventType type, Object data) {
        Instant occurredAt = clock.instant();
        EventEnvelope envelope = new EventEnvelope(UUID.randomUUID(), type.name(), type.version(), occurredAt,
                producer, json.valueToTree(data));
        jdbc.sql("""
                        insert into messaging.outbox_event
                            (event_id, type, version, routing_key, payload, trace_id, occurred_at)
                        values (:id, :type, :version, :routingKey, :payload, :traceId, :occurredAt)""")
                .param("id", envelope.eventId()).param("type", type.name()).param("version", type.version())
                .param("routingKey", type.routingKey()).param("payload", json.writeValueAsString(envelope))
                .param("traceId", TraceContext.currentOrNew()).param("occurredAt", Timestamp.from(occurredAt))
                .update();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                dispatcher.dispatchSoon();
            }
        });
    }
}
