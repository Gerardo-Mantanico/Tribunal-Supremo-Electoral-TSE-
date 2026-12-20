package TSE.GT.electorado.usecases.registration.registervoter.core;

import java.util.UUID;

public record RegisterVoterCommand(
        UUID electionId,
        String citizenCui,
        String departmentCode,
        String municipalityCode
) {
}
