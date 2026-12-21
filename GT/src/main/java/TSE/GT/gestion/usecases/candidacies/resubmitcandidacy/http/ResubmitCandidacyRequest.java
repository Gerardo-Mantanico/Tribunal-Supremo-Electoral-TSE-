package TSE.GT.gestion.usecases.candidacies.resubmitcandidacy.http;

import TSE.GT.gestion.core.moduleapi.Position;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ResubmitCandidacyRequest(
        @NotBlank @Size(max = 13) String candidateCui,
        @NotBlank @Size(max = 160) String candidateName,
        @NotNull Position position,
        @Size(max = 6) String municipalityCode,
        @NotNull UUID photoFileId,
        @NotNull UUID legalDocFileId
) {
}
