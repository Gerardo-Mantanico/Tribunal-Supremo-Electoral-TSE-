package TSE.GT.results.usecases.publishresults.http;

import TSE.GT.results.domain.ElectionResult;
import TSE.GT.results.domain.PublicationStatus;

import java.time.Instant;
import java.util.UUID;

public record PublishPreliminaryResultsResponse(
        UUID electionId, PublicationStatus status, Instant talliedAt, Instant preliminaryPublishedAt,
        Instant finalPublishedAt
) {
    public static PublishPreliminaryResultsResponse from(ElectionResult result) {
        return new PublishPreliminaryResultsResponse(
                result.electionId(), result.status(), result.talliedAt(), result.preliminaryPublishedAt(),
                result.finalPublishedAt());
    }
}
