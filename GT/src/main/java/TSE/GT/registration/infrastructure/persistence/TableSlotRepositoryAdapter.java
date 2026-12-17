package TSE.GT.registration.infrastructure.persistence;

import TSE.GT.registration.domain.TableSlot;
import TSE.GT.registration.domain.TableSlotRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public class TableSlotRepositoryAdapter implements TableSlotRepository {
    private final TableSlotJpaRepository repository;
    public TableSlotRepositoryAdapter(TableSlotJpaRepository repository) { this.repository = repository; }
    public List<TableSlot> findAvailable(UUID electionId, String municipalityCode) {
        return repository.findAvailable(electionId, municipalityCode).stream().map(TableSlotJpaEntity::toDomain).toList();
    }
    public TableSlot reserve(UUID electionId, String municipalityCode) {
        TableSlotJpaEntity slot = repository.findAvailableForUpdate(electionId, municipalityCode).stream().findFirst()
                .orElseThrow(() -> new IllegalStateException("No registration seat is available"));
        TableSlot current = slot.toDomain();
        TableSlot reserved = new TableSlot(current.tableId(), current.electionId(), current.centerId(), current.centerCode(),
                current.tableCode(), current.departmentCode(), current.municipalityCode(), current.capacity(), current.occupied() + 1);
        return repository.save(TableSlotJpaEntity.fromDomain(reserved)).toDomain();
    }
}
