package TSE.GT.electorado.usecases.registration.registervoter.core;

import TSE.GT.electorado.domain.VoterRegistration;

import java.time.Instant;
import java.util.UUID;

public record RegisterVoterResult(
        UUID id,
        UUID electionId,
        UUID tableId,
        UUID centerId,
        String departmentCode,
        String municipalityCode,
        Instant registeredAt
) {
    public static RegisterVoterResult from(VoterRegistration registration) {
        return new RegisterVoterResult(registration.id(), registration.electionId(), registration.tableId(),
                registration.centerId(), registration.departmentCode(), registration.municipalityCode(),
                registration.registeredAt());
    }
}
