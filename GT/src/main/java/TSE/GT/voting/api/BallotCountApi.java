package TSE.GT.voting.api;

import java.util.UUID;

public interface BallotCountApi {
    long countAcceptedBallots(UUID electionId);
}
