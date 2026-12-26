package TSE.notificaciones.usecases.listnotifications.http;

import TSE.notificaciones.domain.Notification;
import TSE.notificaciones.domain.NotificationProcess;
import TSE.notificaciones.domain.NotificationStatus;

import java.time.Instant;
import java.util.UUID;

public record ListNotificationsResponse(
        UUID id, UUID eventId, String recipient, NotificationProcess process, UUID processRef, String subject,
        String body, String reason, NotificationStatus status, int attempts, String error, Instant createdAt,
        Instant nextAttemptAt, Instant sentAt
) {
    public static ListNotificationsResponse from(Notification notification) {
        Notification.Snapshot data = notification.snapshot();
        return new ListNotificationsResponse(data.id(), data.eventId(), data.recipient(), data.process(),
                data.processRef(), data.subject(), data.body(), data.reason(), data.status(), data.attempts(),
                data.error(), data.createdAt(), data.nextAttemptAt(), data.sentAt());
    }
}
