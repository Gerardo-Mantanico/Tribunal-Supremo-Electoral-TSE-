package TSE.empadronamiento.infrastructure.persistence;

import TSE.empadronamiento.core.port.out.ElectionRepository;
import TSE.empadronamiento.domain.RegistrationElection;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JdbcElectionRepository implements ElectionRepository {
    private final JdbcClient jdbc;

    public JdbcElectionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void save(RegistrationElection election) {
        jdbc.sql("""
                        insert into registration.election
                            (id, code, name, registration_deadline, voting_start, voting_end)
                        values (:id, :code, :name, :deadline, :start, :end)
                        on conflict (id) do update set code = excluded.code, name = excluded.name,
                            registration_deadline = excluded.registration_deadline,
                            voting_start = excluded.voting_start, voting_end = excluded.voting_end""")
                .param("id", election.id()).param("code", election.code()).param("name", election.name())
                .param("deadline", Timestamp.from(election.registrationDeadline()))
                .param("start", Timestamp.from(election.votingStart()))
                .param("end", Timestamp.from(election.votingEnd())).update();
    }

    @Override
    public Optional<RegistrationElection> findById(UUID id) {
        return jdbc.sql("""
                        select id, code, name, registration_deadline, voting_start, voting_end
                        from registration.election where id = :id""")
                .param("id", id)
                .query((rs, n) -> new RegistrationElection(rs.getObject("id", UUID.class), rs.getString("code"),
                        rs.getString("name"), rs.getTimestamp("registration_deadline").toInstant(),
                        rs.getTimestamp("voting_start").toInstant(), rs.getTimestamp("voting_end").toInstant()))
                .optional();
    }
}
