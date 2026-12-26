package TSE.GT.gestion.usecases.venues.seatreservations.http;

import TSE.GT.gestion.usecases.venues.seatreservations.core.ReservedSeat;

import java.util.UUID;

public record SeatReservationResponse(UUID reservationId, UUID electionId, UUID tableId, String tableCode,
                                      UUID centerId, String centerCode, String departmentCode,
                                      String municipalityCode) {
    static SeatReservationResponse from(ReservedSeat seat) {
        return new SeatReservationResponse(seat.reservationId(), seat.electionId(), seat.tableId(), seat.tableCode(),
                seat.centerId(), seat.centerCode(), seat.departmentCode(), seat.municipalityCode());
    }
}
