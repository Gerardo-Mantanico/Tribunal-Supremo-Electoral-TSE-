package TSE.votacion.results.domain;

import TSE.votacion.replica.core.moduleapi.Position;

import java.util.UUID;
import java.math.BigDecimal;

public record ResultLine(
        UUID id,
        UUID electionId,
        Position position,
        String scope,
        String scopeCode,
        UUID candidacyId,
        String candidateLabel,
        String partyLabel,
        int votes,
        int totalBallots,
        BigDecimal percentage
) {
}
