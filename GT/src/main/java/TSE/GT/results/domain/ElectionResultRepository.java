package TSE.GT.results.domain;

import java.util.Optional;
import java.util.UUID;

public interface ElectionResultRepository {
    Optional<ElectionResult> findByElectionId(UUID electionId);

    ElectionResult save(ElectionResult result);
}
