package TSE.notificaciones.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Aviso por correo originado en un evento. Decide cuándo puede intentarse otra vez y cuándo se da por fallido:
 * PENDIENTE hasta que se envía (ENVIADA) o agota sus intentos (FALLIDA).
 */
public final class Notification {
    private static final int MAX_ERROR = 500;
    private static final int MAX_SUBJECT = 200;

    private final UUID id;
    private final UUID eventId;
    private final String recipient;
    private final NotificationProcess process;
    private final UUID processRef;
    private final String subject;
    private final String body;
    private final String reason;
    private final String traceId;
    private final Instant createdAt;
    private NotificationStatus status;
    private int attempts;
    private String error;
    private Instant nextAttemptAt;
    private Instant sentAt;

    private Notification(Snapshot data) {
        id = data.id();
        eventId = data.eventId();
        recipient = data.recipient();
        process = data.process();
        processRef = data.processRef();
        subject = data.subject();
        body = data.body();
        reason = data.reason();
        traceId = data.traceId();
        createdAt = data.createdAt();
        status = data.status();
        attempts = data.attempts();
        error = data.error();
        nextAttemptAt = data.nextAttemptAt();
        sentAt = data.sentAt();
    }

    public static Notification pending(UUID eventId, String traceId, Content content, Instant now) {
        return new Notification(new Snapshot(UUID.randomUUID(), eventId, content.recipient(), content.process(),
                content.processRef(), content.subject(), content.body(), content.reason(), traceId,
                NotificationStatus.PENDIENTE, 0, null, now, now, null));
    }

    public static Notification restore(Snapshot data) {
        return new Notification(data);
    }

    /**
     * Aparta el aviso para un intento. Si el proceso cae antes de anotar el resultado, el aviso vuelve a estar
     * disponible cuando vence {@code lease}.
     */
    public void startAttempt(Instant now, Duration lease) {
        requirePending();
        if (now.isBefore(nextAttemptAt)) {
            throw new IllegalStateException("The notification must wait for its next attempt");
        }
        attempts++;
        nextAttemptAt = now.plus(lease);
    }

    public void sent(Instant now) {
        requireAttempt();
        status = NotificationStatus.ENVIADA;
        sentAt = now;
        nextAttemptAt = null;
        error = null;
    }

    public void attemptFailed(String cause, RetryPolicy policy, Instant now) {
        requireAttempt();
        error = truncate(cause == null || cause.isBlank() ? "Error desconocido" : cause, MAX_ERROR);
        if (attempts >= policy.maxAttempts()) {
            status = NotificationStatus.FALLIDA;
            nextAttemptAt = null;
        } else {
            nextAttemptAt = now.plus(policy.backoffAfter(attempts));
        }
    }

    private void requireAttempt() {
        requirePending();
        if (attempts == 0) {
            throw new IllegalStateException("The notification has not been attempted");
        }
    }

    private void requirePending() {
        if (status != NotificationStatus.PENDIENTE) {
            throw new IllegalStateException("The notification already ended as " + status);
        }
    }

    private static String truncate(String value, int max) {
        return value.length() > max ? value.substring(0, max) : value;
    }

    public UUID id() {
        return id;
    }

    public NotificationStatus status() {
        return status;
    }

    public int attempts() {
        return attempts;
    }

    public Snapshot snapshot() {
        return new Snapshot(id, eventId, recipient, process, processRef, subject, body, reason, traceId, status,
                attempts, error, createdAt, nextAttemptAt, sentAt);
    }

    /** Contenido del correo y trámite al que se refiere. */
    public record Content(String recipient, NotificationProcess process, UUID processRef, String subject,
                          String body, String reason) {
        public Content {
            if (recipient == null || recipient.isBlank() || process == null || subject == null || body == null) {
                throw new IllegalArgumentException("Notification content is incomplete");
            }
            // El asunto incluye nombres escritos por usuarios: un salto de línea alteraría las cabeceras.
            subject = truncate(subject.replaceAll("\\p{Cntrl}", " "), MAX_SUBJECT);
        }
    }

    /** Estado completo para guardar, restaurar y consultar. */
    public record Snapshot(UUID id, UUID eventId, String recipient, NotificationProcess process, UUID processRef,
                           String subject, String body, String reason, String traceId, NotificationStatus status,
                           int attempts, String error, Instant createdAt, Instant nextAttemptAt, Instant sentAt) {
    }
}
