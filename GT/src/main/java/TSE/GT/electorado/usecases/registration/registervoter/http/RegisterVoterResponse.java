package TSE.GT.electorado.usecases.registration.registervoter.http;

import TSE.GT.electorado.usecases.registration.registervoter.core.RegisterVoterResult;
import java.time.Instant;
import java.util.UUID;

public record RegisterVoterResponse(UUID id, UUID electionId, UUID tableId, UUID centerId,
                                    String departmentCode, String municipalityCode, Instant registeredAt) {
    static RegisterVoterResponse from(RegisterVoterResult result) {
        return new RegisterVoterResponse(result.id(), result.electionId(), result.tableId(), result.centerId(),
                result.departmentCode(), result.municipalityCode(), result.registeredAt());
    }
}
