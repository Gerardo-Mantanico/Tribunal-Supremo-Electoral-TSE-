package TSE.votacion.results.core.moduleapi;

import TSE.votacion.replica.core.moduleapi.Position;

import java.math.BigDecimal;
import java.util.UUID;

public record ResultLineSummary(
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
