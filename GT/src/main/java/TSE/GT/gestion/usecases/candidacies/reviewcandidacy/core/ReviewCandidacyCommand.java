package TSE.GT.gestion.usecases.candidacies.reviewcandidacy.core;

import TSE.GT.gestion.domain.Candidacy;

public record ReviewCandidacyCommand(Candidacy.Status status, String reason) {
}
