package TSE.votacion.replica.infrastructure.persistence;

import TSE.votacion.replica.domain.Voter;
import TSE.votacion.replica.domain.VoterRepository;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
class JdbcVoterRepository implements VoterRepository {
    private final JdbcClient jdbc;

    JdbcVoterRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void addIfAbsent(Voter voter) {
        jdbc.sql("""
                        insert into replica.voter (election_id, citizen_cui, table_id, center_id, department_code,
                                                   municipality_code, registered_at)
                        values (:election, :cui, :table, :center, :department, :municipality, :registeredAt)
                        on conflict (election_id, citizen_cui) do nothing""")
                .param("election", voter.electionId()).param("cui", voter.citizenCui())
                .param("table", voter.tableId()).param("center", voter.centerId())
                .param("department", voter.departmentCode()).param("municipality", voter.municipalityCode())
                .param("registeredAt", Timestamp.from(voter.registeredAt()))
                .update();
    }

    @Override
    public Optional<Voter> find(UUID electionId, String citizenCui) {
        return jdbc.sql("select * from replica.voter where election_id = :election and citizen_cui = :cui")
                .param("election", electionId).param("cui", citizenCui)
                .query((rs, n) -> new Voter(rs.getObject("election_id", UUID.class), rs.getString("citizen_cui"),
                        rs.getObject("table_id", UUID.class), rs.getObject("center_id", UUID.class),
                        rs.getString("department_code"), rs.getString("municipality_code"),
                        rs.getTimestamp("registered_at").toInstant()))
                .optional();
    }

    @Override
    public long count(UUID electionId) {
        return jdbc.sql("select count(*) from replica.voter where election_id = :election")
                .param("election", electionId).query(Long.class).single();
    }

    @Override
    public Map<String, Long> countByDepartment(UUID electionId) {
        return countBy("department_code", electionId);
    }

    @Override
    public Map<String, Long> countByMunicipality(UUID electionId) {
        return countBy("municipality_code", electionId);
    }

    private Map<String, Long> countBy(String column, UUID electionId) {
        Map<String, Long> totals = new HashMap<>();
        jdbc.sql("select " + column + " as code, count(*) as total from replica.voter "
                        + "where election_id = :election group by " + column)
                .param("election", electionId)
                .query(rs -> {
                    totals.put(rs.getString("code"), rs.getLong("total"));
                });
        return totals;
    }
}
