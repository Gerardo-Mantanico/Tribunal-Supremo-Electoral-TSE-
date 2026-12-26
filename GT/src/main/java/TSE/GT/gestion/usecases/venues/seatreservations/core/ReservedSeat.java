package TSE.GT.gestion.usecases.venues.seatreservations.core;

import TSE.GT.gestion.domain.TableOccupancy;

import java.util.UUID;

public record ReservedSeat(UUID reservationId, UUID electionId, UUID tableId, String tableCode, UUID centerId,
                           String centerCode, String departmentCode, String municipalityCode) {
    static ReservedSeat of(UUID reservationId, TableOccupancy table) {
        return new ReservedSeat(reservationId, table.electionId(), table.tableId(), table.tableCode(),
                table.centerId(), table.centerCode(), table.departmentCode(), table.municipalityCode());
    }
}
