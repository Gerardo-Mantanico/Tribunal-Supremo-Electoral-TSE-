package TSE.votacion.replica.core.moduleapi;

import java.time.Instant;
import java.util.UUID;

public record ElectionSnapshot(UUID id, String code, String name, Instant registrationDeadline, Instant votingStart,
                               Instant votingEnd, ElectionState state) {
    public boolean acceptsVotes(Instant now) {
        return state == ElectionState.ABIERTA && !now.isBefore(votingStart) && now.isBefore(votingEnd);
    }
}
