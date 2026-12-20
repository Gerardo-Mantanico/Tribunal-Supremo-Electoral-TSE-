package TSE.GT.gestion.core.moduleapi;

import java.util.UUID;

public record CandidacySummary(
        UUID id,
        UUID electionId,
        UUID partyId,
        String candidateCui,
        String candidateName,
        Position position,
        String municipalityCode,
        UUID photoFileId
) {
}
