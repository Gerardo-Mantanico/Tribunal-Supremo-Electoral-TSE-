package TSE.empadronamiento.domain;

import java.util.UUID;

/** Lugar que el monolito reservó para el ciudadano. */
public record Seat(UUID tableId, String tableCode, UUID centerId, String centerCode, String departmentCode,
                   MunicipalityCode municipality) {
    public Seat {
        if (tableId == null || tableCode == null || centerId == null || centerCode == null || departmentCode == null
                || municipality == null) {
            throw new IllegalArgumentException("Seat is incomplete");
        }
    }
}
