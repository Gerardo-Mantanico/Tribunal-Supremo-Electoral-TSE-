package TSE.GT.voting.domain;

import java.util.UUID;

public interface BallotRepository {
    Ballot save(Ballot ballot);

    long countByElection(UUID electionId);
}
