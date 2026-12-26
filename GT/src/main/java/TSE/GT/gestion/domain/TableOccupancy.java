package TSE.GT.gestion.domain;

import java.util.UUID;

/**
 * Cupo de una mesa. Es el único lugar del sistema donde cambia la ocupación: los lugares se toman con
 * {@link #reserve()} y se devuelven con {@link #release()}, y nunca se sale del rango [0, capacidad].
 */
public record TableOccupancy(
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
    public TableOccupancy {
        if (capacity <= 0 || occupied < 0 || occupied > capacity) {
            throw new IllegalArgumentException("Invalid table capacity or occupancy");
        }
    }

    public TableOccupancy reserve() {
        if (occupied == capacity) {
            throw new NoSeatAvailableException();
        }
        return withOccupied(occupied + 1);
    }

    public TableOccupancy release() {
        if (occupied == 0) {
            throw new IllegalStateException("The table has no occupied seat to release");
        }
        return withOccupied(occupied - 1);
    }

    private TableOccupancy withOccupied(int value) {
        return new TableOccupancy(tableId, electionId, centerId, centerCode, tableCode, departmentCode,
                municipalityCode, capacity, value);
    }
}
