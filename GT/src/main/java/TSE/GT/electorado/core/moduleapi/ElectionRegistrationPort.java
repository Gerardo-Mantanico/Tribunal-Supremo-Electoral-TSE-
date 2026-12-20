package TSE.GT.electorado.core.moduleapi;

import java.time.Instant;
import java.util.UUID;

public interface ElectionRegistrationPort {
    RegistrationContext requireRegistrationContext(UUID electionId);

    record RegistrationContext(boolean registrationOpen, Instant registrationDeadline, Instant votingStart) {
    }
}
