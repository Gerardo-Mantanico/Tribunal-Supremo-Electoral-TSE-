package TSE.GT.electorado.core.port.out;

import TSE.GT.electorado.domain.TableSlot;

import java.util.List;
import java.util.UUID;

public interface TableSlotRepository {
    List<TableSlot> findAvailable(UUID electionId, String municipalityCode);

    TableSlot reserve(UUID electionId, String municipalityCode);

    void initialize(List<TableSlot> slots);

    List<TableSlot> findByElection(UUID electionId);
}
