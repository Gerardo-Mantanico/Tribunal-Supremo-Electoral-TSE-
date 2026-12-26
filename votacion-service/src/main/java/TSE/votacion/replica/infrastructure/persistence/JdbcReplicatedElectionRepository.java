package TSE.votacion.replica.infrastructure.persistence;

import TSE.votacion.replica.core.moduleapi.BallotApi;
import TSE.votacion.replica.core.moduleapi.ElectionState;
import TSE.votacion.replica.core.moduleapi.Position;
import TSE.votacion.replica.core.moduleapi.TerritoryApi;
import TSE.votacion.replica.domain.ElectionCatalog;
import TSE.votacion.replica.domain.ReplicatedElection;
import TSE.votacion.replica.domain.ReplicatedElectionRepository;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
class JdbcReplicatedElectionRepository implements ReplicatedElectionRepository, BallotApi, TerritoryApi {
    private static final String BALLOT = """
            select candidacy_id, position, municipality_code, candidate_name, party_name, party_acronym, photo_file_id
            from replica.ballot_entry where election_id = :election""";
    private static final String BALLOT_ORDER =
            " order by position desc, municipality_code nulls first, party_acronym, candidacy_id";

    private final JdbcClient jdbc;

    JdbcReplicatedElectionRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean addIfAbsent(ReplicatedElection election, ElectionCatalog catalog) {
        int added = jdbc.sql("""
                        insert into replica.election (id, code, name, registration_deadline, voting_start, voting_end, state)
                        values (:id, :code, :name, :deadline, :start, :end, :state)
                        on conflict (id) do nothing""")
                .param("id", election.id()).param("code", election.code()).param("name", election.name())
                .param("deadline", Timestamp.from(election.registrationDeadline()))
                .param("start", Timestamp.from(election.votingStart()))
                .param("end", Timestamp.from(election.votingEnd()))
                .param("state", election.state().name())
                .update();
        if (added == 0) {
            return false;
        }
        catalog.departmentByMunicipality().forEach((municipality, department) -> jdbc.sql("""
                        insert into replica.municipality (election_id, code, department_code)
                        values (:election, :code, :department)""")
                .param("election", election.id()).param("code", municipality).param("department", department)
                .update());
        catalog.ballot().forEach(entry -> jdbc.sql("""
                        insert into replica.ballot_entry (election_id, candidacy_id, position, municipality_code,
                                                          candidate_name, party_name, party_acronym, photo_file_id)
                        values (:election, :candidacy, :position, :municipality, :candidate, :party, :acronym, :photo)""")
                .param("election", election.id()).param("candidacy", entry.candidacyId())
                .param("position", entry.position().name()).param("municipality", entry.municipalityCode())
                .param("candidate", entry.candidateName()).param("party", entry.partyName())
                .param("acronym", entry.partyAcronym()).param("photo", entry.photoFileId())
                .update());
        return true;
    }

    @Override
    public Optional<ReplicatedElection> find(UUID electionId) {
        return find(electionId, "");
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<ReplicatedElection> findForShare(UUID electionId) {
        return find(electionId, " for share");
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<ReplicatedElection> findForUpdate(UUID electionId) {
        return find(electionId, " for update");
    }

    private Optional<ReplicatedElection> find(UUID electionId, String lock) {
        return jdbc.sql("select * from replica.election where id = :id" + lock).param("id", electionId)
                .query((rs, n) -> ReplicatedElection.restore(rs.getObject("id", UUID.class), rs.getString("code"),
                        rs.getString("name"), instant(rs, "registration_deadline"), instant(rs, "voting_start"),
                        instant(rs, "voting_end"), ElectionState.valueOf(rs.getString("state")),
                        instant(rs, "opened_at"), instant(rs, "closed_at")))
                .optional();
    }

    @Override
    public void updateState(ReplicatedElection election) {
        jdbc.sql("""
                        update replica.election set state = :state, opened_at = cast(:opened as timestamptz),
                            closed_at = cast(:closed as timestamptz) where id = :id""")
                .param("state", election.state().name())
                .param("opened", timestamp(election.openedAt())).param("closed", timestamp(election.closedAt()))
                .param("id", election.id()).update();
    }

    @Override
    public List<BallotEntry> ballotFor(UUID electionId, String municipalityCode) {
        return jdbc.sql(BALLOT + " and (municipality_code is null or municipality_code = :municipality)" + BALLOT_ORDER)
                .param("election", electionId).param("municipality", municipalityCode)
                .query(JdbcReplicatedElectionRepository::entry).list();
    }

    @Override
    public List<BallotEntry> allEntries(UUID electionId) {
        return jdbc.sql(BALLOT + BALLOT_ORDER).param("election", electionId)
                .query(JdbcReplicatedElectionRepository::entry).list();
    }

    @Override
    public Map<String, String> departmentByMunicipality(UUID electionId) {
        Map<String, String> departments = new HashMap<>();
        jdbc.sql("select code, department_code from replica.municipality where election_id = :election")
                .param("election", electionId)
                .query(rs -> {
                    departments.put(rs.getString("code"), rs.getString("department_code"));
                });
        return departments;
    }

    private static BallotEntry entry(ResultSet rs, int row) throws SQLException {
        return new BallotEntry(rs.getObject("candidacy_id", UUID.class), Position.valueOf(rs.getString("position")),
                rs.getString("municipality_code"), rs.getString("candidate_name"), rs.getString("party_name"),
                rs.getString("party_acronym"), rs.getObject("photo_file_id", UUID.class));
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toInstant();
    }

    private static Timestamp timestamp(Instant value) {
        return value == null ? null : Timestamp.from(value);
    }
}
