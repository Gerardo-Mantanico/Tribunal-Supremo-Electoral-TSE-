package TSE.notificaciones.core.port.out;

import TSE.notificaciones.domain.Notification;
import TSE.notificaciones.domain.NotificationProcess;
import TSE.notificaciones.domain.NotificationStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface NotificationRepository {
    /** @return falso si ese evento ya había generado un aviso */
    boolean addIfNew(Notification notification);

    void update(Notification notification);

    /** Aviso cuyo turno ya llegó, bloqueado hasta el fin de la transacción; omite los que toma otra instancia. */
    Optional<Notification> lockNextDue(Instant now);

    /** Los filtros nulos no se aplican. */
    List<Notification> search(NotificationStatus status, NotificationProcess process, int page, int size);

    long count(NotificationStatus status, NotificationProcess process);
}
