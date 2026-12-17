package TSE.GT.registration.domain;

import java.time.Instant;
import java.util.UUID;

public record VoterRegistration(
        UUID id,
        UUID electionId,
        String citizenCui,
        UUID tableId,
        UUID centerId,
        String departmentCode,
        String municipalityCode,
        boolean enabledAtRegistration,
        Instant registeredAt
) {
}
