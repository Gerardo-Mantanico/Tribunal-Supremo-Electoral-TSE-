package TSE.GT.gestion.infrastructure.persistence.parties;

import TSE.GT.gestion.domain.Party;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.JdbcTypeCode;
import java.time.Instant;
import java.sql.Types;
import java.util.UUID;

@Entity
@Table(name="party", schema="parties")
public class PartyJpaEntity {
    @Id private UUID id;
    @Column(name="election_id", nullable=false) private UUID electionId;
    @Column(nullable=false, length=100) private String name;
    @Column(nullable=false, length=10) private String acronym;
    @JdbcTypeCode(Types.CHAR) @Column(nullable=false, columnDefinition="char(8)") private String phone;
    @Column(name="logo_file_id", nullable=false) private UUID logoFileId;
    @Column(name="document_file_id", nullable=false) private UUID documentFileId;
    @Column(name="representative_cui", nullable=false, length=13) private String representativeCui;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=10) private Party.PartyStatus status;
    @Version @Column(nullable=false) private long version;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    protected PartyJpaEntity() { }
    private PartyJpaEntity(Party p) { id=p.id(); electionId=p.electionId(); name=p.name(); acronym=p.acronym(); phone=p.phone(); logoFileId=p.logoFileId(); documentFileId=p.documentFileId(); representativeCui=p.representativeCui(); status=p.status(); version=p.version(); createdAt=p.createdAt(); }
    static PartyJpaEntity fromDomain(Party p) { return new PartyJpaEntity(p); }
    Party toDomain() { return new Party(id,electionId,name,acronym,phone,logoFileId,documentFileId,representativeCui,status,version,createdAt); }
}
