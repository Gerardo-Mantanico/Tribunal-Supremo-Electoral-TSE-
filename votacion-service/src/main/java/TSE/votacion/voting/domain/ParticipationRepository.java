package TSE.votacion.voting.domain;

import java.util.UUID;

public interface ParticipationRepository {
    /** @return {@code false} si el ciudadano ya había participado, incluso en una petición simultánea */
    boolean registerOnce(Participation participation);

    boolean existsByElectionAndCitizen(UUID electionId, String citizenCui);

    long countByElection(UUID electionId);
}
