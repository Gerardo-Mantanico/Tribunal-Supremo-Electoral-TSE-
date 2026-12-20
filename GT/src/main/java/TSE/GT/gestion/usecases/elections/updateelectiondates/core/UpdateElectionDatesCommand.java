package TSE.GT.gestion.usecases.elections.updateelectiondates.core;

import java.time.Instant;

public record UpdateElectionDatesCommand(
        Instant partyDeadline,
        Instant candidacyDeadline,
        Instant registrationDeadline,
        Instant votingStart,
        Instant votingEnd
) {
}
