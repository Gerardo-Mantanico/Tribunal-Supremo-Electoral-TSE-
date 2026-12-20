package TSE.GT.gestion.infrastructure.persistence.parties;

import TSE.GT.gestion.domain.Party;
import TSE.GT.gestion.domain.PartyReview;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "party_review", schema = "parties")
public class PartyReviewJpaEntity {
    @Id private UUID id;
    @Column(name = "party_id", nullable = false) private UUID partyId;
    @Enumerated(EnumType.STRING) @Column(name = "from_status", length = 10) private Party.PartyStatus fromStatus;
    @Enumerated(EnumType.STRING) @Column(name = "to_status", nullable = false, length = 10) private Party.PartyStatus toStatus;
    @Column(length = 500) private String reason;
    @Column(nullable = false, length = 40) private String actor;
    @Column(nullable = false) private Instant at;

    protected PartyReviewJpaEntity() { }

    private PartyReviewJpaEntity(PartyReview r) {
        this.id = r.id(); this.partyId = r.partyId(); this.fromStatus = r.fromStatus();
        this.toStatus = r.toStatus(); this.reason = r.reason(); this.actor = r.actor(); this.at = r.at();
    }

    static PartyReviewJpaEntity fromDomain(PartyReview review) { return new PartyReviewJpaEntity(review); }

    PartyReview toDomain() { return new PartyReview(id, partyId, fromStatus, toStatus, reason, actor, at); }
}
