package TSE.GT.gestion.core.moduleapi;

import java.util.UUID;

public record PartySummary(
        UUID id,
        UUID electionId,
        String name,
        String acronym,
        String representativeCui,
        PartyStatus status
) {
}
