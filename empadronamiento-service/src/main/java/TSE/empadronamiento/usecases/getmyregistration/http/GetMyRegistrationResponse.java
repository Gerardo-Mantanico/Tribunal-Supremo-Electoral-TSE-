package TSE.empadronamiento.usecases.getmyregistration.http;

import TSE.empadronamiento.domain.VoterRegistration;

import java.time.Instant;
import java.util.UUID;

public record GetMyRegistrationResponse(UUID id, UUID electionId, String citizenCui, UUID tableId, String tableCode,
                                        UUID centerId, String centerCode, String departmentCode,
                                        String municipalityCode, boolean enabledAtRegistration,
                                        Instant registeredAt) {
    static GetMyRegistrationResponse from(VoterRegistration registration) {
        return new GetMyRegistrationResponse(registration.id(), registration.electionId(),
                registration.citizen().value(), registration.seat().tableId(), registration.seat().tableCode(),
                registration.seat().centerId(), registration.seat().centerCode(),
                registration.seat().departmentCode(), registration.seat().municipality().value(),
                registration.enabledAtRegistration(), registration.registeredAt());
    }
}
