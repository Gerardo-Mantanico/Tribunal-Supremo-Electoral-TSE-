package TSE.GT.gestion.usecases.candidacies.resubmitcandidacy.core;

import TSE.GT.gestion.core.moduleapi.Position;

import java.util.UUID;

public record ResubmitCandidacyCommand(String candidateCui, String candidateName, Position position,
                                       String municipalityCode, UUID photoFileId, UUID legalDocFileId) {
}
