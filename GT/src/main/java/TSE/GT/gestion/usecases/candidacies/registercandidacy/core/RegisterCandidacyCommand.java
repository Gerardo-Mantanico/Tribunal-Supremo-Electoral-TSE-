package TSE.GT.gestion.usecases.candidacies.registercandidacy.core;

import TSE.GT.gestion.core.moduleapi.Position;

import java.util.UUID;

public record RegisterCandidacyCommand(
        UUID partyId,
        String candidateCui,
        String candidateName,
        Position position,
        String municipalityCode,
        UUID photoFileId,
        UUID legalDocFileId
) {
}
