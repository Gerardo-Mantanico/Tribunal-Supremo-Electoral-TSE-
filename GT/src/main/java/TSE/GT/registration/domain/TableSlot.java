package TSE.GT.registration.domain;

import java.util.UUID;

public record TableSlot(
        UUID tableId,
        UUID electionId,
        UUID centerId,
        String centerCode,
        String tableCode,
        String departmentCode,
        String municipalityCode,
        int capacity,
        int occupied
) {
    public TableSlot {
        if (capacity <= 0 || occupied < 0 || occupied > capacity) {
            throw new IllegalArgumentException("Invalid table slot capacity or occupancy");
        }
    }
}
