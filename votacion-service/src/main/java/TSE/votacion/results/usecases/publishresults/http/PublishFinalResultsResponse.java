package TSE.votacion.results.usecases.publishresults.http;

import TSE.votacion.results.domain.ElectionResult;
import TSE.votacion.results.domain.PublicationStatus;

import java.time.Instant;
import java.util.UUID;

public record PublishFinalResultsResponse(
        UUID electionId, PublicationStatus status, Instant talliedAt, Instant preliminaryPublishedAt,
        Instant finalPublishedAt
) {
    public static PublishFinalResultsResponse from(ElectionResult result) {
        return new PublishFinalResultsResponse(
                result.electionId(), result.status(), result.talliedAt(), result.preliminaryPublishedAt(),
                result.finalPublishedAt());
    }
}
