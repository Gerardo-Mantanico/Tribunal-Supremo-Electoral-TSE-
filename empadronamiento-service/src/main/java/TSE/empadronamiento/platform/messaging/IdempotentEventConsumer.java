package TSE.empadronamiento.platform.messaging;

import TSE.empadronamiento.platform.shared.trace.TraceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Procesa cada evento una sola vez. El identificador se registra en {@code messaging.processed_event} en la misma
 * transacción que su efecto: si el efecto falla, el registro también se revierte y el evento se reintenta.
 */
@Component
public class IdempotentEventConsumer {
    private static final Logger log = LoggerFactory.getLogger(IdempotentEventConsumer.class);

    private final JdbcClient jdbc;
    private final JsonMapper json;
    private final TransactionTemplate transaction;

    public IdempotentEventConsumer(JdbcClient jdbc, JsonMapper json, PlatformTransactionManager transactionManager) {
        this.jdbc = jdbc;
        this.json = json;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    public void consume(Message message, Consumer<EventEnvelope> effect) {
        String traceId = Objects.toString(message.getMessageProperties().getHeader(TraceContext.HEADER), null);
        TraceContext.runWith(traceId, () -> process(message, effect));
    }

    private void process(Message message, Consumer<EventEnvelope> effect) {
        EventEnvelope event = json.readValue(message.getBody(), EventEnvelope.class);
        transaction.executeWithoutResult(status -> {
            if (!registerIfNew(event)) {
                log.info("Duplicate event ignored type={} eventId={}", event.type(), event.eventId());
                return;
            }
            effect.accept(event);
            log.info("Event processed type={} eventId={}", event.type(), event.eventId());
        });
    }

    private boolean registerIfNew(EventEnvelope event) {
        return jdbc.sql("""
                        insert into messaging.processed_event (event_id, type) values (:id, :type)
                        on conflict (event_id) do nothing""")
                .param("id", event.eventId()).param("type", event.type()).update() == 1;
    }

    /** Convierte los datos del evento al modelo propio del consumidor; ignora los campos que no conoce. */
    public <T> T data(EventEnvelope event, Class<T> type) {
        return json.treeToValue(event.data(), type);
    }
}
