package TSE.GT.voting.domain;

import java.util.UUID;

public interface ParticipationRepository {
    Participation save(Participation participation);

    long countByElection(UUID electionId);
}
