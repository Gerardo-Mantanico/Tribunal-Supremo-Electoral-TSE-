package TSE.GT.voting.domain;

import java.util.UUID;

public interface ParticipationRepository {
    Participation save(Participation participation);

    boolean existsByElectionAndCitizen(UUID electionId, String citizenCui);

    long countByElection(UUID electionId);
}
