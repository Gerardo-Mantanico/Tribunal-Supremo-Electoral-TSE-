package TSE.GT.gestion.infrastructure.persistence.venues;

import TSE.GT.gestion.domain.VotingTable;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "voting_table", schema = "venues")
public class VotingTableJpaEntity {
    @Id private UUID id;
    @Column(name = "center_id", nullable = false) private UUID centerId;
    @Column(nullable = false, length = 20) private String code;
    @Column(nullable = false) private int capacity;
    protected VotingTableJpaEntity() { }
    private VotingTableJpaEntity(VotingTable t) { id=t.id(); centerId=t.centerId(); code=t.code(); capacity=t.capacity(); }
    static VotingTableJpaEntity fromDomain(VotingTable t) { return new VotingTableJpaEntity(t); }
    VotingTable toDomain() { return new VotingTable(id, centerId, code, capacity); }
}
