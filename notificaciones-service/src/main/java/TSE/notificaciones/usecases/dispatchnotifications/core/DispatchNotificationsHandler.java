package TSE.notificaciones.usecases.dispatchnotifications.core;

import TSE.notificaciones.core.port.out.MailSender;
import TSE.notificaciones.core.port.out.NotificationRepository;
import TSE.notificaciones.domain.Notification;
import TSE.notificaciones.domain.RetryPolicy;
import TSE.notificaciones.platform.shared.trace.TraceContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Envía los avisos cuyo turno llegó. El intento se aparta y se anota en transacciones cortas; durante el SMTP no hay
 * ninguna abierta. Si el proceso cae justo después de enviar, el aviso se repite al vencer la reserva: es el único
 * caso en que un correo puede salir dos veces.
 */
@Service
public class DispatchNotificationsHandler {
    private static final Logger log = LoggerFactory.getLogger(DispatchNotificationsHandler.class);
    private static final int MAX_PER_RUN = 100;

    private final NotificationRepository notifications;
    private final MailSender mail;
    private final RetryPolicy policy;
    private final TransactionTemplate transaction;
    private final Duration lease;

    public DispatchNotificationsHandler(NotificationRepository notifications, MailSender mail, RetryPolicy policy,
                                        PlatformTransactionManager transactionManager,
                                        @Value("${notifications.attempt-lease:60s}") Duration lease) {
        this.notifications = notifications;
        this.mail = mail;
        this.policy = policy;
        this.transaction = new TransactionTemplate(transactionManager);
        this.lease = lease;
    }

    public void execute() {
        for (int sent = 0; sent < MAX_PER_RUN; sent++) {
            Optional<Notification> next = transaction.execute(status -> claimNext());
            if (next.isEmpty()) {
                return;
            }
            Notification notification = next.get();
            TraceContext.runWith(notification.snapshot().traceId(), () -> attempt(notification));
        }
    }

    private Optional<Notification> claimNext() {
        Optional<Notification> due = notifications.lockNextDue(Instant.now());
        due.ifPresent(notification -> {
            notification.startAttempt(Instant.now(), lease);
            notifications.update(notification);
        });
        return due;
    }

    private void attempt(Notification notification) {
        Notification.Snapshot data = notification.snapshot();
        try {
            mail.send(data.recipient(), data.subject(), data.body());
            notification.sent(Instant.now());
        } catch (RuntimeException failure) {
            notification.attemptFailed(failure.getMessage(), policy, Instant.now());
            // El mensaje de un error SMTP puede contener la dirección: en el log solo va el tipo.
            log.warn("Notification attempt failed id={} attempt={} status={} cause={}", notification.id(),
                    notification.attempts(), notification.status(), failure.getClass().getSimpleName());
        }
        notifications.update(notification);
        if (notification.snapshot().sentAt() != null) {
            log.info("Notification sent id={} attempts={}", notification.id(), notification.attempts());
        }
    }
}
