package TSE.GT.electorado.core.moduleapi;

import java.util.List;
import java.util.UUID;

public interface RegistrationSetupApi {
    void initialize(UUID electionId, List<TableSlotSnapshot> slots);

    record TableSlotSnapshot(
            UUID tableId,
            UUID centerId,
            String centerCode,
            String tableCode,
            String departmentCode,
            String municipalityCode,
            int capacity
    ) {
    }
}
