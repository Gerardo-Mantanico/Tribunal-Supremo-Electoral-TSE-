package TSE.GT.results.domain;

import java.time.Instant;
import java.util.UUID;

public record ElectionResult(UUID electionId, PublicationStatus status, Instant talliedAt,
                             Instant preliminaryPublishedAt, Instant finalPublishedAt) {
}
