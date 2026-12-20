package TSE.GT.gestion.usecases.elections.createelection.http;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record CreateElectionRequest(
        @NotBlank String code,
        @NotBlank String name,
        @NotNull @Future Instant partyDeadline,
        @NotNull @Future Instant candidacyDeadline,
        @NotNull @Future Instant registrationDeadline,
        @NotNull @Future Instant votingStart,
        @NotNull @Future Instant votingEnd
) {
}
