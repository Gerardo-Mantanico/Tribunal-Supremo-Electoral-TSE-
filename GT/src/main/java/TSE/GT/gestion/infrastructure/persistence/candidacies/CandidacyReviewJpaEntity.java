package TSE.GT.gestion.infrastructure.persistence.candidacies;

import TSE.GT.gestion.domain.Candidacy;
import TSE.GT.gestion.domain.CandidacyReview;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "candidacy_review", schema = "candidacies")
public class CandidacyReviewJpaEntity {
    @Id private UUID id;
    @Column(name = "candidacy_id", nullable = false) private UUID candidacyId;
    @Enumerated(EnumType.STRING) @Column(name = "from_status", length = 10) private Candidacy.Status fromStatus;
    @Enumerated(EnumType.STRING) @Column(name = "to_status", nullable = false, length = 10) private Candidacy.Status toStatus;
    @Column(length = 500) private String reason;
    @Column(nullable = false, length = 40) private String actor;
    @Column(nullable = false) private Instant at;

    protected CandidacyReviewJpaEntity() { }

    private CandidacyReviewJpaEntity(CandidacyReview r) {
        this.id = r.id(); this.candidacyId = r.candidacyId(); this.fromStatus = r.fromStatus();
        this.toStatus = r.toStatus(); this.reason = r.reason(); this.actor = r.actor(); this.at = r.at();
    }

    static CandidacyReviewJpaEntity fromDomain(CandidacyReview review) { return new CandidacyReviewJpaEntity(review); }

    CandidacyReview toDomain() { return new CandidacyReview(id, candidacyId, fromStatus, toStatus, reason, actor, at); }
}
