package TSE.GT.voting.api;

import java.util.UUID;

public interface VotingQueryApi {
    long countParticipation(UUID electionId);
}
