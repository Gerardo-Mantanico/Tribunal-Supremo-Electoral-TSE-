package TSE.votacion.results.core.moduleapi;

import java.time.Instant;
import java.util.UUID;

public interface TallyApi {
    void tally(UUID electionId, Instant talliedAt);
}
