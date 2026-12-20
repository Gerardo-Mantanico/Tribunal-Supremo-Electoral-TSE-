package TSE.GT.platform.notifications.infrastructure.persistence;

import TSE.GT.platform.notifications.domain.*;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="notification", schema="notifications")
public class NotificationJpaEntity {
    @Id private UUID id;
    @Column(nullable=false, length=254) private String recipient;
    @Column(nullable=false, length=30) private String process;
    @Column(name="process_ref") private UUID processRef;
    @Column(nullable=false, length=200) private String subject;
    @Column(nullable=false, columnDefinition="text") private String body;
    @Column(length=500) private String reason;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=10) private NotificationStatus status;
    @Column(nullable=false) private int attempts;
    @Column(length=500) private String error;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    @Column(name="sent_at") private Instant sentAt;
    protected NotificationJpaEntity() { }
    private NotificationJpaEntity(Notification n) { id=n.id(); recipient=n.recipient(); process=n.process(); processRef=n.processRef(); subject=n.subject(); body=n.body(); reason=n.reason(); status=n.status(); attempts=n.attempts(); error=n.error(); createdAt=n.createdAt(); sentAt=n.sentAt(); }
    static NotificationJpaEntity fromDomain(Notification n) { return new NotificationJpaEntity(n); }
    Notification toDomain() { return new Notification(id,recipient,process,processRef,subject,body,reason,status,attempts,error,createdAt,sentAt); }
}
