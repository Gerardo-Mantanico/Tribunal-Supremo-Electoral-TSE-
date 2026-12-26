package TSE.votacion.results.domain;

import java.util.Optional;
import java.util.UUID;

public interface ElectionResultRepository {
    Optional<ElectionResult> findByElectionId(UUID electionId);

    /** Bloquea el resultado: dos administradores no pueden publicarlo a la vez. */
    Optional<ElectionResult> findForUpdate(UUID electionId);

    ElectionResult save(ElectionResult result);
}
