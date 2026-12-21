package TSE.GT.gestion.usecases.candidacies.listcandidacies.core;

import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.gestion.domain.Candidacy;

import java.util.UUID;

/** {@code representativeCui} es null para revisores y administrador. */
public record ListCandidaciesQuery(
        UUID electionId,
        Candidacy.Status status,
        Position position,
        String municipalityCode,
        String representativeCui
) {
}
