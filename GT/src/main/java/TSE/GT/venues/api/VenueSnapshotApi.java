package TSE.GT.venues.api;

import TSE.GT.venues.domain.Center;
import TSE.GT.venues.domain.VotingTable;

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
