package TSE.notificaciones.usecases.listnotifications.core;

import TSE.notificaciones.core.port.out.NotificationRepository;
import TSE.notificaciones.domain.Notification;
import TSE.notificaciones.domain.NotificationProcess;
import TSE.notificaciones.domain.NotificationStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ListNotificationsHandler {
    private static final int MAX_SIZE = 200;

    private final NotificationRepository notifications;

    public ListNotificationsHandler(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    public Page execute(NotificationStatus status, NotificationProcess process, int page, int size) {
        if (page < 0 || size < 1 || size > MAX_SIZE) {
            throw new IllegalArgumentException("page must be zero or positive and size between 1 and " + MAX_SIZE);
        }
        return new Page(notifications.search(status, process, page, size), notifications.count(status, process));
    }

    public record Page(List<Notification> notifications, long total) {
    }
}
