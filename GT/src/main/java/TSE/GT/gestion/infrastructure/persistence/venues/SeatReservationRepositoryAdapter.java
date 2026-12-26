package TSE.GT.gestion.infrastructure.persistence.venues;

import TSE.GT.gestion.domain.SeatReservation;
import TSE.GT.gestion.domain.SeatReservationRepository;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public class SeatReservationRepositoryAdapter implements SeatReservationRepository {
    private final JdbcClient jdbc;

    public SeatReservationRepositoryAdapter(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<SeatReservation> lockAndFind(UUID id) {
        // Un FOR UPDATE no protege una fila que aún no existe; el candado por identificador sí.
        jdbc.sql("select 1 from (select pg_advisory_xact_lock(hashtextextended(:id, 0))) as locked")
                .param("id", id.toString()).query(Integer.class).single();
        return jdbc.sql("""
                        select id, election_id, municipality_code, table_id, status, reserved_at, released_at
                        from venues.seat_reservation where id = :id""")
                .param("id", id)
                .query((rs, n) -> new SeatReservation(rs.getObject("id", UUID.class),
                        rs.getObject("election_id", UUID.class), rs.getString("municipality_code"),
                        rs.getObject("table_id", UUID.class), SeatReservation.Status.valueOf(rs.getString("status")),
                        instant(rs.getTimestamp("reserved_at")), instant(rs.getTimestamp("released_at"))))
                .optional();
    }

    @Override
    public void save(SeatReservation reservation) {
        jdbc.sql("""
                        insert into venues.seat_reservation
                            (id, election_id, municipality_code, table_id, status, reserved_at, released_at)
                        values (:id, :election, :municipality, :table, :status, :reservedAt, :releasedAt)
                        on conflict (id) do update
                            set status = excluded.status, released_at = excluded.released_at""")
                .param("id", reservation.id()).param("election", reservation.electionId())
                .param("municipality", reservation.municipalityCode()).param("table", reservation.tableId())
                .param("status", reservation.status().name())
                .param("reservedAt", timestamp(reservation.reservedAt()))
                .param("releasedAt", timestamp(reservation.releasedAt()))
                .update();
    }

    private static Instant instant(Timestamp value) {
        return value == null ? null : value.toInstant();
    }

    private static Timestamp timestamp(Instant value) {
        return value == null ? null : Timestamp.from(value);
    }
}
