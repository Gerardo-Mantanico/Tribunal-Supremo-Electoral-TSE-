package TSE.GT.platform.notifications.domain;

import java.time.Instant;
import java.util.UUID;

public record Notification(UUID id, String recipient, String process, UUID processRef, String subject,
                           String body, String reason, NotificationStatus status, int attempts,
                           String error, Instant createdAt, Instant sentAt) {
}
