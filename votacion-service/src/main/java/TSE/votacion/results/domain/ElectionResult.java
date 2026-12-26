package TSE.votacion.results.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Resultado escrutado y su publicación: sin publicar, preliminar y definitivo, siempre en ese orden. */
public record ElectionResult(UUID electionId, PublicationStatus status, Instant talliedAt,
                             Instant preliminaryPublishedAt, Instant finalPublishedAt) {
    public ElectionResult {
        Objects.requireNonNull(electionId, "electionId");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(talliedAt, "talliedAt");
    }

    public static ElectionResult tallied(UUID electionId, Instant talliedAt) {
        return new ElectionResult(electionId, PublicationStatus.SIN_PUBLICAR, talliedAt, null, null);
    }

    public ElectionResult publishPreliminary(Instant at) {
        if (status != PublicationStatus.SIN_PUBLICAR) {
            throw new IllegalStateException("Preliminary results have already been published");
        }
        return new ElectionResult(electionId, PublicationStatus.PRELIMINAR, talliedAt, at, null);
    }

    public ElectionResult publishFinal(Instant at) {
        if (status == PublicationStatus.SIN_PUBLICAR) {
            throw new IllegalStateException("Preliminary results must be published first");
        }
        if (status == PublicationStatus.DEFINITIVO) {
            throw new IllegalStateException("Final results have already been published");
        }
        return new ElectionResult(electionId, PublicationStatus.DEFINITIVO, talliedAt, preliminaryPublishedAt, at);
    }
}
