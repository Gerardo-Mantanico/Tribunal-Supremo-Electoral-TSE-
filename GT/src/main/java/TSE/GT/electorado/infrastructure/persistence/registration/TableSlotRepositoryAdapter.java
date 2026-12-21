package TSE.GT.electorado.infrastructure.persistence.registration;

import TSE.GT.electorado.domain.TableSlot;
import TSE.GT.electorado.core.port.out.TableSlotRepository;
import TSE.GT.electorado.core.exception.RegistrationCapacityExceededException;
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
                .orElseThrow(RegistrationCapacityExceededException::new);
        TableSlot current = slot.toDomain();
        TableSlot reserved = new TableSlot(current.tableId(), current.electionId(), current.centerId(), current.centerCode(),
                current.tableCode(), current.departmentCode(), current.municipalityCode(), current.capacity(), current.occupied() + 1);
        return repository.save(TableSlotJpaEntity.fromDomain(reserved)).toDomain();
    }

    @Override
    public void initialize(List<TableSlot> slots) {
        repository.saveAll(slots.stream().map(TableSlotJpaEntity::fromDomain).toList());
    }

    @Override
    public List<TableSlot> findByElection(UUID electionId) {
        return repository.findByElectionIdOrderByDepartmentCodeAscMunicipalityCodeAscCenterCodeAscTableCodeAsc(electionId)
                .stream().map(TableSlotJpaEntity::toDomain).toList();
    }
}
