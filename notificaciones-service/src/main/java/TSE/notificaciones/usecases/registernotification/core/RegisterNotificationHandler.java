package TSE.notificaciones.usecases.registernotification.core;

import TSE.notificaciones.core.port.out.NotificationRepository;
import TSE.notificaciones.domain.Notification;
import TSE.notificaciones.platform.shared.trace.TraceContext;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

/** Anota el aviso como PENDIENTE; el correo sale después, fuera del consumo del evento. */
@Service
public class RegisterNotificationHandler {
    private final NotificationRepository notifications;

    public RegisterNotificationHandler(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    public void execute(UUID eventId, Notification.Content content) {
        notifications.addIfNew(Notification.pending(eventId, TraceContext.currentOrNew(), content, Instant.now()));
    }
}
