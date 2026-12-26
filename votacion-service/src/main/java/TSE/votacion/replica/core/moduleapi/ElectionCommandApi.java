package TSE.votacion.replica.core.moduleapi;

import java.util.UUID;

public interface ElectionCommandApi {
    void markPublished(UUID electionId);
}
