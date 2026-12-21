package TSE.GT.gestion.usecases.venues.occupancyreport.core;

import java.util.UUID;

/** Una fila del reporte; {@code registered} es el número de empadronados (lugares ocupados). */
public record OccupancyRow(String departmentCode, String municipalityCode, UUID centerId, String centerCode,
                           UUID tableId, String tableCode, int tables, int capacity, int registered) {

    public int available() {
        return capacity - registered;
    }

    public double occupancyPercentage() {
        return capacity == 0 ? 0 : Math.round(registered * 10000.0 / capacity) / 100.0;
    }

    OccupancyRow plus(OccupancyRow other) {
        return new OccupancyRow(departmentCode, municipalityCode, centerId, centerCode, tableId, tableCode,
                tables + other.tables, capacity + other.capacity, registered + other.registered);
    }
}
