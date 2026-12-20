package TSE.GT.platform.notifications.domain;

import java.util.List;
import java.util.UUID;

public interface NotificationRepository {
    Notification save(Notification notification);
    List<Notification> findAll(NotificationStatus status, String process);
}
