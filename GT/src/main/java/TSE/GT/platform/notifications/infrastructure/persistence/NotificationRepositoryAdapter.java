package TSE.GT.platform.notifications.infrastructure.persistence;

import TSE.GT.platform.notifications.domain.*;
import org.springframework.stereotype.Repository;
import java.util.*;

@Repository
public class NotificationRepositoryAdapter implements NotificationRepository {
    private final NotificationJpaRepository repository;
    public NotificationRepositoryAdapter(NotificationJpaRepository repository) { this.repository=repository; }
    public Notification save(Notification n) { return repository.save(NotificationJpaEntity.fromDomain(n)).toDomain(); }
    public List<Notification> findAll(NotificationStatus status, String process) { return (status == null && process == null ? repository.findAll() : status != null && process != null ? repository.findByStatusAndProcess(status,process) : repository.findAll()).stream().map(NotificationJpaEntity::toDomain).filter(n -> process == null || process.equals(n.process())).toList(); }
}
