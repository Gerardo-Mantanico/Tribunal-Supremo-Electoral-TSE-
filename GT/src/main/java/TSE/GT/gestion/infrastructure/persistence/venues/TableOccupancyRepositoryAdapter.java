package TSE.GT.gestion.infrastructure.persistence.venues;

import TSE.GT.gestion.domain.TableOccupancy;
import TSE.GT.gestion.domain.TableOccupancyRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class TableOccupancyRepositoryAdapter implements TableOccupancyRepository {
    private final TableOccupancyJpaRepository repository;

    public TableOccupancyRepositoryAdapter(TableOccupancyJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void initialize(List<TableOccupancy> tables) {
        repository.saveAll(tables.stream().map(TableOccupancyJpaEntity::fromDomain).toList());
    }

    @Override
    public Optional<TableOccupancy> lockFirstAvailable(UUID electionId, String municipalityCode) {
        return repository.findAvailableForUpdate(electionId, municipalityCode).stream().findFirst()
                .map(TableOccupancyJpaEntity::toDomain);
    }

    @Override
    public TableOccupancy lockById(UUID tableId) {
        return repository.findByIdForUpdate(tableId).map(TableOccupancyJpaEntity::toDomain)
                .orElseThrow(() -> new NoSuchElementException("Table occupancy was not found"));
    }

    @Override
    public TableOccupancy save(TableOccupancy table) {
        return repository.save(TableOccupancyJpaEntity.fromDomain(table)).toDomain();
    }

    @Override
    public Map<UUID, Integer> occupiedByTable(UUID electionId) {
        return repository.findByElectionId(electionId).stream().map(TableOccupancyJpaEntity::toDomain)
                .collect(Collectors.toMap(TableOccupancy::tableId, TableOccupancy::occupied));
    }
}
