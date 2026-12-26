package TSE.votacion.replica.domain;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface VoterRepository {
    /** Guarda al empadronado; si ya estaba, no cambia nada. */
    void addIfAbsent(Voter voter);

    Optional<Voter> find(UUID electionId, String citizenCui);

    long count(UUID electionId);

    Map<String, Long> countByDepartment(UUID electionId);

    Map<String, Long> countByMunicipality(UUID electionId);
}
