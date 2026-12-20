package TSE.GT.platform.notifications.infrastructure.persistence;
import TSE.GT.platform.notifications.domain.NotificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface NotificationJpaRepository extends JpaRepository<NotificationJpaEntity, UUID> { List<NotificationJpaEntity> findByStatusAndProcess(NotificationStatus status, String process); }
