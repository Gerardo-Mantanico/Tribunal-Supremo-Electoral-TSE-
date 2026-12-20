package TSE.GT.gestion.usecases.candidacies.registercandidacy.http;

import TSE.GT.gestion.core.moduleapi.Position;
import jakarta.validation.constraints.*;
import java.util.UUID;

public record RegisterCandidacyRequest(@NotNull UUID partyId, @NotBlank @Size(max=13) String candidateCui, @NotBlank @Size(max=160) String candidateName, @NotNull Position position, @Size(max=6) String municipalityCode, @NotNull UUID photoFileId, @NotNull UUID legalDocFileId) { }
