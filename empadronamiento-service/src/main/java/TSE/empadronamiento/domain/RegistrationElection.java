package TSE.empadronamiento.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

/** Copia local de una elección programada; la mantiene el evento EleccionProgramada. */
public record RegistrationElection(UUID id, String code, String name, Instant registrationDeadline,
                                   Instant votingStart, Instant votingEnd) {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Guatemala");

    public RegistrationElection {
        if (id == null || registrationDeadline == null || votingStart == null || votingEnd == null
                || registrationDeadline.isAfter(votingStart) || !votingStart.isBefore(votingEnd)) {
            throw new IllegalArgumentException("Election dates are not valid");
        }
    }

    public void requireOpenAt(Instant now) {
        if (!now.isBefore(registrationDeadline)) {
            throw new IllegalStateException("Voter registration is closed");
        }
    }

    public LocalDate votingDay() {
        return votingStart.atZone(BUSINESS_ZONE).toLocalDate();
    }
}
