package TSE.GT.gestion.domain;

import java.time.Instant;
import java.util.UUID;

public record CandidacyReview(UUID id, UUID candidacyId, Candidacy.Status fromStatus, Candidacy.Status toStatus,
                              String reason, String actor, Instant at) {
    public CandidacyReview {
        if (id == null || candidacyId == null || fromStatus == null || toStatus == null) {
            throw new IllegalArgumentException("Review identifiers and statuses are required");
        }
        if (actor == null || actor.isBlank() || actor.length() > 40) throw new IllegalArgumentException("Review actor is invalid");
        if (reason != null && reason.length() > 500) throw new IllegalArgumentException("Review reason is too long");
    }
}
