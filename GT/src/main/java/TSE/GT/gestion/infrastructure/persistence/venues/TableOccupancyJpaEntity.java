package TSE.GT.gestion.infrastructure.persistence.venues;

import TSE.GT.gestion.domain.TableOccupancy;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "table_occupancy", schema = "venues")
public class TableOccupancyJpaEntity {
    @Id private UUID tableId;
    @Column(name = "election_id", nullable = false) private UUID electionId;
    @Column(name = "center_id", nullable = false) private UUID centerId;
    @Column(name = "center_code", nullable = false, length = 20) private String centerCode;
    @Column(name = "table_code", nullable = false, length = 20) private String tableCode;
    @Column(name = "department_code", nullable = false, length = 4) private String departmentCode;
    @Column(name = "municipality_code", nullable = false, length = 6) private String municipalityCode;
    @Column(nullable = false) private int capacity;
    @Column(nullable = false) private int occupied;

    protected TableOccupancyJpaEntity() { }

    private TableOccupancyJpaEntity(TableOccupancy value) {
        tableId = value.tableId(); electionId = value.electionId(); centerId = value.centerId();
        centerCode = value.centerCode(); tableCode = value.tableCode(); departmentCode = value.departmentCode();
        municipalityCode = value.municipalityCode(); capacity = value.capacity(); occupied = value.occupied();
    }

    static TableOccupancyJpaEntity fromDomain(TableOccupancy value) { return new TableOccupancyJpaEntity(value); }

    TableOccupancy toDomain() {
        return new TableOccupancy(tableId, electionId, centerId, centerCode, tableCode, departmentCode,
                municipalityCode, capacity, occupied);
    }
}
