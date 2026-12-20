package TSE.GT.gestion.usecases.elections.createelection.core;

import java.time.Instant;

public record CreateElectionCommand(
        String code,
        String name,
        Instant partyDeadline,
        Instant candidacyDeadline,
        Instant registrationDeadline,
        Instant votingStart,
        Instant votingEnd
) {
}
