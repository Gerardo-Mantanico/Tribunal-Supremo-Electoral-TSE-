package TSE.GT.gestion.core.moduleapi;

import java.util.List;
import java.util.UUID;

public interface VenueSnapshotApi {
    List<VenueTableSnapshot> snapshot(UUID electionId);

    record VenueTableSnapshot(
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
