package TSE.GT.platform.notifications.features.listnotifications;

import TSE.GT.platform.notifications.domain.Notification;
import TSE.GT.platform.notifications.domain.NotificationStatus;

import java.time.Instant;
import java.util.UUID;

public record ListNotificationsResponse(
        UUID id, String recipient, String process, UUID processRef, String subject, String body,
        String reason, NotificationStatus status, int attempts, String error, Instant createdAt,
        Instant sentAt
) {
    public static ListNotificationsResponse from(Notification notification) {
        return new ListNotificationsResponse(
                notification.id(), notification.recipient(), notification.process(),
                notification.processRef(), notification.subject(), notification.body(),
                notification.reason(), notification.status(), notification.attempts(),
                notification.error(), notification.createdAt(), notification.sentAt());
    }
}
