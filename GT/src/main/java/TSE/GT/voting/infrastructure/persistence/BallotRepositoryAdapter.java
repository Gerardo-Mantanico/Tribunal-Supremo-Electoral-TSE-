package TSE.GT.voting.infrastructure.persistence;
import TSE.GT.voting.domain.*;
import org.springframework.stereotype.Repository;
import java.util.UUID;
@Repository
public class BallotRepositoryAdapter implements BallotRepository {
    private final BallotJpaRepository ballots;
    private final SelectionJpaRepository selections;
    public BallotRepositoryAdapter(BallotJpaRepository ballots, SelectionJpaRepository selections) { this.ballots=ballots; this.selections=selections; }
    public Ballot save(Ballot value) {
        ballots.save(BallotJpaEntity.fromDomain(value));
        value.selections().forEach(selection -> selections.save(SelectionJpaEntity.fromDomain(value.id(), selection)));
        return value;
    }
    public long countByElection(UUID electionId) { return ballots.countByElectionId(electionId); }
}
