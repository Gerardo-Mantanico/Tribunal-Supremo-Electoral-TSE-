package TSE.GT.gestion.usecases.elections.updateelectiondates.http;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;

public record UpdateElectionDatesRequest(
        @NotNull Instant partyDeadline,
        @NotNull Instant candidacyDeadline,
        @NotNull Instant registrationDeadline,
        @NotNull Instant votingStart,
        @NotNull Instant votingEnd
) { }
