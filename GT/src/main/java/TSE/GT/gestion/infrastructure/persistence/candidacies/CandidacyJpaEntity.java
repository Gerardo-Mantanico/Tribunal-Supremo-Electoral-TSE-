package TSE.GT.gestion.infrastructure.persistence.candidacies;

import TSE.GT.gestion.domain.Candidacy;
import TSE.GT.gestion.core.moduleapi.Position;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "candidacy", schema = "candidacies")
public class CandidacyJpaEntity {
    @Id private UUID id;
    @Column(name="election_id", nullable=false) private UUID electionId;
    @Column(name="party_id", nullable=false) private UUID partyId;
    @Column(name="candidate_cui", nullable=false, length=13) private String candidateCui;
    @Column(name="candidate_name", nullable=false, length=160) private String candidateName;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=10) private Position position;
    @Column(name="municipality_code", length=6) private String municipalityCode;
    @Column(name="photo_file_id", nullable=false) private UUID photoFileId;
    @Column(name="legal_doc_file_id", nullable=false) private UUID legalDocFileId;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=10) private Candidacy.Status status;
    @Version @Column(nullable=false) private long version;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    protected CandidacyJpaEntity() { }
    private CandidacyJpaEntity(Candidacy c) { id=c.id(); electionId=c.electionId(); partyId=c.partyId(); candidateCui=c.candidateCui(); candidateName=c.candidateName(); position=c.position(); municipalityCode=c.municipalityCode(); photoFileId=c.photoFileId(); legalDocFileId=c.legalDocFileId(); status=c.status(); version=c.version(); createdAt=c.createdAt(); }
    static CandidacyJpaEntity fromDomain(Candidacy c) { return new CandidacyJpaEntity(c); }
    Candidacy toDomain() { return new Candidacy(id,electionId,partyId,candidateCui,candidateName,position,municipalityCode,status,photoFileId,legalDocFileId,version,createdAt); }
}
