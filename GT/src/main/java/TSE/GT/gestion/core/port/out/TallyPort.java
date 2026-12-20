package TSE.GT.gestion.core.port.out;

import java.time.Instant;
import java.util.UUID;

public interface TallyPort {
    void tally(UUID electionId, Instant talliedAt);
}
