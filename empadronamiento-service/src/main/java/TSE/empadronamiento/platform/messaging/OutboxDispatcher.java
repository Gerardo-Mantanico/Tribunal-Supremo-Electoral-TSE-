package TSE.empadronamiento.platform.messaging;

import TSE.empadronamiento.platform.shared.trace.TraceContext;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Envía los eventos pendientes en orden y los marca publicados solo cuando RabbitMQ los confirma y los pudo
 * enrutar. Se detiene en el primer fallo para no alterar el orden. Un evento puede enviarse dos veces (entrega
 * «al menos una vez»), por eso los consumidores son idempotentes.
 */
@Component
public class OutboxDispatcher {
    private static final Logger log = LoggerFactory.getLogger(OutboxDispatcher.class);
    private static final long SINGLE_DISPATCHER_LOCK = 7_340_001L;
    private static final int BATCH = 50;

    private final JdbcClient jdbc;
    private final RabbitTemplate rabbit;
    private final TransactionTemplate transaction;
    private final boolean enabled;
    private final long confirmTimeoutMs;
    private final int retentionDays;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(
            Thread.ofPlatform().name("outbox-dispatcher").daemon().factory());

    public OutboxDispatcher(JdbcClient jdbc, RabbitTemplate rabbit, PlatformTransactionManager transactionManager,
                            @Value("${messaging.outbox.enabled:true}") boolean enabled,
                            @Value("${messaging.outbox.confirm-timeout-ms:5000}") long confirmTimeoutMs,
                            @Value("${messaging.outbox.retention-days:7}") int retentionDays) {
        this.jdbc = jdbc;
        this.rabbit = rabbit;
        this.transaction = new TransactionTemplate(transactionManager);
        this.enabled = enabled;
        this.confirmTimeoutMs = confirmTimeoutMs;
        this.retentionDays = retentionDays;
    }

    /** Envío inmediato tras confirmar la transacción, sin hacer esperar a la petición HTTP. */
    public void dispatchSoon() {
        if (enabled) {
            executor.execute(this::dispatchPending);
        }
    }

    @Scheduled(fixedDelayString = "${messaging.outbox.poll-ms:2000}")
    void recoverPending() {
        if (enabled) {
            executor.execute(this::dispatchPending);
        }
    }

    /** Los eventos ya enviados contienen datos personales: no se conservan más de lo necesario. */
    @Scheduled(fixedDelayString = "${messaging.outbox.purge-ms:3600000}")
    void purgePublished() {
        jdbc.sql("delete from messaging.outbox_event where published_at < now() - make_interval(days => :days)")
                .param("days", retentionDays).update();
    }

    void dispatchPending() {
        try {
            transaction.executeWithoutResult(status -> {
                boolean mine = jdbc.sql("select pg_try_advisory_xact_lock(:lock)")
                        .param("lock", SINGLE_DISPATCHER_LOCK).query(Boolean.class).single();
                if (!mine) {
                    return;
                }
                for (Pending event : pending()) {
                    if (!send(event)) {
                        return;
                    }
                }
            });
        } catch (RuntimeException ex) {
            log.warn("Outbox dispatch interrupted: {}", ex.getMessage());
        }
    }

    private List<Pending> pending() {
        return jdbc.sql("""
                        select seq, event_id, type, routing_key, payload, trace_id from messaging.outbox_event
                        where published_at is null order by seq limit :batch""")
                .param("batch", BATCH)
                .query((rs, n) -> new Pending(rs.getLong("seq"), rs.getObject("event_id", UUID.class),
                        rs.getString("type"), rs.getString("routing_key"), rs.getString("payload"),
                        rs.getString("trace_id")))
                .list();
    }

    private boolean send(Pending event) {
        String error = null;
        try {
            CorrelationData correlation = new CorrelationData(event.eventId().toString());
            rabbit.send(MessagingTopology.EXCHANGE, event.routingKey(), toMessage(event), correlation);
            CorrelationData.Confirm confirm = correlation.getFuture().get(confirmTimeoutMs, TimeUnit.MILLISECONDS);
            if (!confirm.ack()) {
                error = "RabbitMQ rejected the message: " + confirm.reason();
            } else if (correlation.getReturned() != null) {
                error = "No queue is bound to " + event.routingKey();
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            error = "Interrupted while waiting for the confirmation";
        } catch (Exception ex) {
            error = ex.getClass().getSimpleName() + ": " + ex.getMessage();
        }
        if (error == null) {
            jdbc.sql("update messaging.outbox_event set published_at = now(), attempts = attempts + 1, "
                            + "last_error = null where seq = :seq").param("seq", event.seq()).update();
            TraceContext.runWith(event.traceId(), () ->
                    log.info("Event published type={} eventId={}", event.type(), event.eventId()));
            return true;
        }
        String detail = error.length() > 500 ? error.substring(0, 500) : error;
        jdbc.sql("update messaging.outbox_event set attempts = attempts + 1, last_error = :error where seq = :seq")
                .param("error", detail).param("seq", event.seq()).update();
        TraceContext.runWith(event.traceId(), () -> log.warn("Event not published yet, will retry type={} eventId={} "
                + "cause={}", event.type(), event.eventId(), detail));
        return false;
    }

    private static Message toMessage(Pending event) {
        return MessageBuilder.withBody(event.payload().getBytes(StandardCharsets.UTF_8))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .setContentEncoding(StandardCharsets.UTF_8.name())
                .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                .setMessageId(event.eventId().toString())
                .setType(event.type())
                .setHeader(TraceContext.HEADER, event.traceId())
                .build();
    }

    @PreDestroy
    void stop() {
        executor.shutdown();
    }

    private record Pending(long seq, UUID eventId, String type, String routingKey, String payload, String traceId) {
    }
}
