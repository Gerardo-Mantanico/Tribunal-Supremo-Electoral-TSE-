package TSE.GT.registration.domain;

import java.util.List;
import java.util.UUID;

public interface TableSlotRepository {
    List<TableSlot> findAvailable(UUID electionId, String municipalityCode);

    TableSlot reserve(UUID electionId, String municipalityCode);
}
