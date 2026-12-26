package TSE.empadronamiento.infrastructure.monolith;

import TSE.empadronamiento.core.port.out.SeatReservations;
import TSE.empadronamiento.domain.MunicipalityCode;
import TSE.empadronamiento.domain.Seat;
import TSE.empadronamiento.platform.client.RemoteRejectionException;
import TSE.empadronamiento.platform.client.ResilientCaller;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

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
        AtomicInteger attempts = new AtomicInteger();
        try {
            ReservedSeat seat = caller.call(() -> {
                attempts.incrementAndGet();
                return client.put().uri(PATH, reservationId).contentType(MediaType.APPLICATION_JSON)
                        .body(new ReservationRequest(electionId, municipality.value()))
                        .retrieve().body(ReservedSeat.class);
            });
            return new Seat(seat.tableId(), seat.tableCode(), seat.centerId(), seat.centerCode(),
                    seat.departmentCode(), new MunicipalityCode(seat.municipalityCode()));
        } catch (RemoteRejectionException rejection) {
            if (rejection.status() != 409) {
                throw MonolithErrors.unexpected(rejection);
            }
            throw new RejectedException(rejection.getMessage(), attempts.get() > 1);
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
