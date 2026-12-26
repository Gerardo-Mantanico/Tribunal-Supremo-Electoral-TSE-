package TSE.votacion.results.infrastructure.persistence;

import TSE.votacion.results.domain.*;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name="election_result", schema="results")
public class ElectionResultJpaEntity {
    @Id @Column(name="election_id") private UUID electionId;
    @Enumerated(EnumType.STRING) @Column(name="publication_status", nullable=false, length=12) private PublicationStatus status;
    @Column(name="tallied_at", nullable=false) private Instant talliedAt;
    @Column(name="preliminary_published_at") private Instant preliminaryPublishedAt;
    @Column(name="final_published_at") private Instant finalPublishedAt;
    protected ElectionResultJpaEntity() { }
    private ElectionResultJpaEntity(ElectionResult r) { electionId=r.electionId(); status=r.status(); talliedAt=r.talliedAt(); preliminaryPublishedAt=r.preliminaryPublishedAt(); finalPublishedAt=r.finalPublishedAt(); }
    static ElectionResultJpaEntity fromDomain(ElectionResult r) { return new ElectionResultJpaEntity(r); }
    ElectionResult toDomain() { return new ElectionResult(electionId,status,talliedAt,preliminaryPublishedAt,finalPublishedAt); }
}
