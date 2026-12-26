package TSE.empadronamiento.infrastructure.persistence;

import TSE.empadronamiento.core.port.out.VoterRegistrationRepository;
import TSE.empadronamiento.domain.Cui;
import TSE.empadronamiento.domain.MunicipalityCode;
import TSE.empadronamiento.domain.Seat;
import TSE.empadronamiento.domain.VoterRegistration;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JdbcVoterRegistrationRepository implements VoterRegistrationRepository {
    private final JdbcClient jdbc;

    public JdbcVoterRegistrationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void add(VoterRegistration registration) {
        Seat seat = registration.seat();
        jdbc.sql("""
                        insert into registration.voter_registration
                            (id, election_id, citizen_cui, table_id, table_code, center_id, center_code,
                             department_code, municipality_code, enabled_at_registration, registered_at)
                        values (:id, :election, :cui, :table, :tableCode, :center, :centerCode, :department,
                                :municipality, :enabled, :registeredAt)""")
                .param("id", registration.id()).param("election", registration.electionId())
                .param("cui", registration.citizen().value())
                .param("table", seat.tableId()).param("tableCode", seat.tableCode())
                .param("center", seat.centerId()).param("centerCode", seat.centerCode())
                .param("department", seat.departmentCode()).param("municipality", seat.municipality().value())
                .param("enabled", registration.enabledAtRegistration())
                .param("registeredAt", Timestamp.from(registration.registeredAt())).update();
    }

    @Override
    public Optional<VoterRegistration> find(UUID electionId, Cui citizen) {
        return jdbc.sql("""
                        select * from registration.voter_registration
                        where election_id = :election and citizen_cui = :cui""")
                .param("election", electionId).param("cui", citizen.value())
                .query((rs, n) -> new VoterRegistration(rs.getObject("id", UUID.class),
                        rs.getObject("election_id", UUID.class), citizen,
                        new Seat(rs.getObject("table_id", UUID.class), rs.getString("table_code"),
                                rs.getObject("center_id", UUID.class), rs.getString("center_code"),
                                rs.getString("department_code"),
                                new MunicipalityCode(rs.getString("municipality_code"))),
                        rs.getBoolean("enabled_at_registration"), rs.getTimestamp("registered_at").toInstant()))
                .optional();
    }
}
