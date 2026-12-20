package TSE.GT.gestion.usecases.candidacies.reviewcandidacy.http;

import TSE.GT.gestion.domain.Candidacy;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewCandidacyRequest(
        @NotNull Candidacy.Status status,
        @Size(max = 500) String reason
) { }
