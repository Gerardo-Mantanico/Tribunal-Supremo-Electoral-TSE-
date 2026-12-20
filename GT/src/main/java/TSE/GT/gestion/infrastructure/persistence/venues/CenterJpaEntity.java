package TSE.GT.gestion.infrastructure.persistence.venues;

import TSE.GT.gestion.domain.Center;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "center", schema = "venues")
public class CenterJpaEntity {
    @Id private UUID id;
    @Column(name = "election_id", nullable = false) private UUID electionId;
    @Column(nullable = false, length = 20) private String code;
    @Column(nullable = false, length = 150) private String name;
    @Column(nullable = false, length = 250) private String address;
    @Column(name = "department_code", nullable = false, length = 4) private String departmentCode;
    @Column(name = "municipality_code", nullable = false, length = 6) private String municipalityCode;
    protected CenterJpaEntity() { }
    private CenterJpaEntity(Center c) { id=c.id(); electionId=c.electionId(); code=c.code(); name=c.name(); address=c.address(); departmentCode=c.departmentCode(); municipalityCode=c.municipalityCode(); }
    static CenterJpaEntity fromDomain(Center c) { return new CenterJpaEntity(c); }
    Center toDomain() { return new Center(id, electionId, code, name, address, departmentCode, municipalityCode); }
}
