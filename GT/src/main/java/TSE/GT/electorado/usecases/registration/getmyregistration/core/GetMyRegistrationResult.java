package TSE.GT.electorado.usecases.registration.getmyregistration.core;

import TSE.GT.electorado.domain.VoterRegistration;

import java.time.Instant;
import java.util.UUID;

public record GetMyRegistrationResult(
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
    public static GetMyRegistrationResult from(VoterRegistration registration) {
        return new GetMyRegistrationResult(registration.id(), registration.electionId(), registration.citizenCui(),
                registration.tableId(), registration.centerId(), registration.departmentCode(),
                registration.municipalityCode(), registration.enabledAtRegistration(), registration.registeredAt());
    }
}
