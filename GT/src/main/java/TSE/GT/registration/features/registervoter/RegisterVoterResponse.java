package TSE.GT.registration.features.registervoter;

import TSE.GT.registration.domain.VoterRegistration;
import java.time.Instant;
import java.util.UUID;

public record RegisterVoterResponse(UUID id, UUID electionId, UUID tableId, UUID centerId,
                                    String departmentCode, String municipalityCode, Instant registeredAt) {
    static RegisterVoterResponse from(VoterRegistration value) {
        return new RegisterVoterResponse(value.id(), value.electionId(), value.tableId(), value.centerId(),
                value.departmentCode(), value.municipalityCode(), value.registeredAt());
    }
}
