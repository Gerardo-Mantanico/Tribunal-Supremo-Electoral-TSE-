package TSE.GT.elections.api;

import TSE.GT.elections.domain.Election;
import TSE.GT.elections.domain.ElectionState;

import java.time.Instant;
import java.util.UUID;

public interface ElectionQueryApi {
    Election requireById(UUID electionId);

    void requireState(UUID electionId, ElectionState state, Instant now);
}
