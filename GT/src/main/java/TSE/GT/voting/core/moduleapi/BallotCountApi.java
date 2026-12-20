package TSE.GT.voting.core.moduleapi;

import java.util.UUID;

public interface BallotCountApi {
    long countAcceptedBallots(UUID electionId);
}
