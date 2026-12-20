package TSE.GT.electorado.infrastructure.persistence.registration;

import TSE.GT.electorado.domain.TableSlot;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "table_slot", schema = "registration")
public class TableSlotJpaEntity {
    @Id private UUID tableId;
    @Column(name = "election_id", nullable = false) private UUID electionId;
    @Column(name = "center_id", nullable = false) private UUID centerId;
    @Column(name = "center_code", nullable = false, length = 20) private String centerCode;
    @Column(name = "table_code", nullable = false, length = 20) private String tableCode;
    @Column(name = "department_code", nullable = false, length = 4) private String departmentCode;
    @Column(name = "municipality_code", nullable = false, length = 6) private String municipalityCode;
    @Column(nullable = false) private int capacity;
    @Column(nullable = false) private int occupied;

    protected TableSlotJpaEntity() { }

    private TableSlotJpaEntity(TableSlot value) {
        tableId = value.tableId(); electionId = value.electionId(); centerId = value.centerId();
        centerCode = value.centerCode(); tableCode = value.tableCode(); departmentCode = value.departmentCode();
        municipalityCode = value.municipalityCode(); capacity = value.capacity(); occupied = value.occupied();
    }

    static TableSlotJpaEntity fromDomain(TableSlot value) { return new TableSlotJpaEntity(value); }

    TableSlot toDomain() {
        return new TableSlot(tableId, electionId, centerId, centerCode, tableCode, departmentCode,
                municipalityCode, capacity, occupied);
    }
}
