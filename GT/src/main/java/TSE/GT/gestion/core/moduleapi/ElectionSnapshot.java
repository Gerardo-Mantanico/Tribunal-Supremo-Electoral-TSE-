package TSE.GT.gestion.core.moduleapi;

import java.time.Instant;
import java.util.UUID;

public record ElectionSnapshot(
        UUID id,
        String code,
        String name,
        Instant partyDeadline,
        Instant candidacyDeadline,
        Instant registrationDeadline,
        Instant votingStart,
        Instant votingEnd,
        ElectionState state,
        long version
) {
}
