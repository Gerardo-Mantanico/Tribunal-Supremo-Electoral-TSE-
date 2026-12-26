package TSE.notificaciones.infrastructure.persistence;

import TSE.notificaciones.core.port.out.NotificationRepository;
import TSE.notificaciones.domain.Notification;
import TSE.notificaciones.domain.NotificationProcess;
import TSE.notificaciones.domain.NotificationStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JdbcNotificationRepository implements NotificationRepository {
    private static final String FILTER = """

            where (cast(:status as varchar) is null or status = :status)
              and (cast(:process as varchar) is null or process = :process)""";

    private final JdbcClient jdbc;

    public JdbcNotificationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean addIfNew(Notification notification) {
        Notification.Snapshot data = notification.snapshot();
        return jdbc.sql("""
                        insert into notifications.notification
                            (id, event_id, recipient, process, process_ref, subject, body, reason, trace_id, status,
                             attempts, error, created_at, next_attempt_at, sent_at)
                        values (:id, :event, :recipient, :process, :processRef, :subject, :body, :reason, :trace,
                                :status, :attempts, :error, :createdAt, :nextAttemptAt, :sentAt)
                        on conflict (event_id) do nothing""")
                .param("id", data.id()).param("event", data.eventId()).param("recipient", data.recipient())
                .param("process", data.process().name()).param("processRef", data.processRef())
                .param("subject", data.subject()).param("body", data.body()).param("reason", data.reason())
                .param("trace", data.traceId()).param("status", data.status().name())
                .param("attempts", data.attempts()).param("error", data.error())
                .param("createdAt", timestamp(data.createdAt()))
                .param("nextAttemptAt", timestamp(data.nextAttemptAt()))
                .param("sentAt", timestamp(data.sentAt())).update() == 1;
    }

    @Override
    public void update(Notification notification) {
        Notification.Snapshot data = notification.snapshot();
        jdbc.sql("""
                        update notifications.notification set status = :status, attempts = :attempts, error = :error,
                            next_attempt_at = :nextAttemptAt, sent_at = :sentAt
                        where id = :id""")
                .param("status", data.status().name()).param("attempts", data.attempts())
                .param("error", data.error()).param("nextAttemptAt", timestamp(data.nextAttemptAt()))
                .param("sentAt", timestamp(data.sentAt())).param("id", data.id()).update();
    }

    @Override
    public Optional<Notification> lockNextDue(Instant now) {
        return jdbc.sql("""
                        select * from notifications.notification
                        where status = 'PENDIENTE' and next_attempt_at <= :now
                        order by next_attempt_at limit 1 for update skip locked""")
                .param("now", timestamp(now)).query((rs, n) -> toNotification(rs)).optional();
    }

    @Override
    public List<Notification> search(NotificationStatus status, NotificationProcess process, int page, int size) {
        return jdbc.sql("select * from notifications.notification" + FILTER
                        + " order by created_at desc, id limit :size offset :offset")
                .param("status", name(status)).param("process", name(process))
                .param("size", size).param("offset", (long) page * size)
                .query((rs, n) -> toNotification(rs)).list();
    }

    @Override
    public long count(NotificationStatus status, NotificationProcess process) {
        return jdbc.sql("select count(*) from notifications.notification" + FILTER)
                .param("status", name(status)).param("process", name(process)).query(Long.class).single();
    }

    private static Notification toNotification(ResultSet rs) throws SQLException {
        return Notification.restore(new Notification.Snapshot(rs.getObject("id", UUID.class),
                rs.getObject("event_id", UUID.class), rs.getString("recipient"),
                NotificationProcess.valueOf(rs.getString("process")), rs.getObject("process_ref", UUID.class),
                rs.getString("subject"), rs.getString("body"), rs.getString("reason"), rs.getString("trace_id"),
                NotificationStatus.valueOf(rs.getString("status")), rs.getInt("attempts"), rs.getString("error"),
                instant(rs.getTimestamp("created_at")), instant(rs.getTimestamp("next_attempt_at")),
                instant(rs.getTimestamp("sent_at"))));
    }

    private static String name(Enum<?> value) {
        return value == null ? null : value.name();
    }

    private static Instant instant(Timestamp value) {
        return value == null ? null : value.toInstant();
    }

    private static Timestamp timestamp(Instant value) {
        return value == null ? null : Timestamp.from(value);
    }
}
