package TSE.GT.gestion.core.moduleapi;

import java.time.Instant;
import java.util.UUID;

public interface ElectionQueryApi {
    ElectionSnapshot requireById(UUID electionId);

    void requireState(UUID electionId, ElectionState state, Instant now);
}
