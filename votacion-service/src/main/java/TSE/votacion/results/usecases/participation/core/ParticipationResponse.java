package TSE.votacion.results.usecases.participation.core;

import java.math.BigDecimal;
import java.util.UUID;

public record ParticipationResponse(
        UUID electionId,
        String level,
        String code,
        long registered,
        long acceptedBallots,
        BigDecimal participationPercentage,
        BigDecimal abstentionPercentage
) { }
