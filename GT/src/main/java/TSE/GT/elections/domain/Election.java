package TSE.GT.elections.domain;

import java.time.Instant;
import java.util.UUID;

public record Election(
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
    public Election {
        if (partyDeadline == null || candidacyDeadline == null || registrationDeadline == null
                || votingStart == null || votingEnd == null) {
            throw new IllegalArgumentException("Election deadlines are required");
        }
        if (!(partyDeadline.isBefore(candidacyDeadline)
                && candidacyDeadline.isBefore(registrationDeadline)
                && !registrationDeadline.isAfter(votingStart)
                && votingStart.isBefore(votingEnd))) {
            throw new IllegalArgumentException("Election deadlines are out of order");
        }
    }
}
