package TSE.empadronamiento.infrastructure.monolith;

import TSE.empadronamiento.core.port.out.SeatReservations;
import TSE.empadronamiento.domain.MunicipalityCode;
import TSE.empadronamiento.domain.Seat;
import TSE.empadronamiento.platform.client.RemoteRejectionException;
import TSE.empadronamiento.platform.client.ResilientCaller;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import java.util.UUID;

class MonolithSeatReservations implements SeatReservations {
    private static final String PATH = "/internal/seat-reservations/{id}";

    private final RestClient client;
    private final ResilientCaller caller;

    MonolithSeatReservations(RestClient client, ResilientCaller caller) {
        this.client = client;
        this.caller = caller;
    }

    @Override
    public Seat reserve(UUID reservationId, UUID electionId, MunicipalityCode municipality) {
        try {
            ReservedSeat seat = caller.call(() -> client.put().uri(PATH, reservationId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new ReservationRequest(electionId, municipality.value()))
                    .retrieve().body(ReservedSeat.class));
            return new Seat(seat.tableId(), seat.tableCode(), seat.centerId(), seat.centerCode(),
                    seat.departmentCode(), new MunicipalityCode(seat.municipalityCode()));
        } catch (RemoteRejectionException rejection) {
            throw new RejectedException(rejection.getMessage());
        }
    }

    @Override
    public void release(UUID reservationId) {
        caller.call(() -> client.delete().uri(PATH, reservationId).retrieve().toBodilessEntity());
    }

    record ReservationRequest(UUID electionId, String municipalityCode) {
    }

    record ReservedSeat(UUID tableId, String tableCode, UUID centerId, String centerCode, String departmentCode,
                        String municipalityCode) {
    }
}
