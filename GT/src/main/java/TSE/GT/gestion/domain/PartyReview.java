package TSE.GT.gestion.domain;

import java.time.Instant;
import java.util.UUID;

public record PartyReview(UUID id, UUID partyId, Party.PartyStatus fromStatus, Party.PartyStatus toStatus,
                          String reason, String actor, Instant at) {
    public PartyReview {
        if (id == null || partyId == null || fromStatus == null || toStatus == null) {
            throw new IllegalArgumentException("Review identifiers and statuses are required");
        }
        if (actor == null || actor.isBlank() || actor.length() > 40) throw new IllegalArgumentException("Review actor is invalid");
        if (reason != null && reason.length() > 500) throw new IllegalArgumentException("Review reason is too long");
    }
}
