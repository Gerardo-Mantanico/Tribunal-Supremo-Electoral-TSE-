package TSE.GT.gestion.domain;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface TableOccupancyRepository {
    void initialize(List<TableOccupancy> tables);

    /** Primera mesa con cupo del municipio, bloqueada hasta el fin de la transacción. */
    Optional<TableOccupancy> lockFirstAvailable(UUID electionId, String municipalityCode);

    TableOccupancy lockById(UUID tableId);

    TableOccupancy save(TableOccupancy table);

    /** Lugares tomados por mesa; vacío antes de programar la elección. */
    Map<UUID, Integer> occupiedByTable(UUID electionId);
}
