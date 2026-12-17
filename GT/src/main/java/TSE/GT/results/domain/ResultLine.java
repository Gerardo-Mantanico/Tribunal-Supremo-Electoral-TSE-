package TSE.GT.results.domain;

import TSE.GT.candidacies.domain.Position;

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
