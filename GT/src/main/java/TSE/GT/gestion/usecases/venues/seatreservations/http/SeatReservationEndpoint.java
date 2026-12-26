package TSE.GT.gestion.usecases.venues.seatreservations.http;

import TSE.GT.gestion.usecases.venues.seatreservations.core.ReserveSeatCommand;
import TSE.GT.gestion.usecases.venues.seatreservations.core.ReservedSeat;
import TSE.GT.gestion.usecases.venues.seatreservations.core.SeatReservationHandler;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/internal/seat-reservations/{reservationId}")
@PreAuthorize("hasRole('SERVICE')")
@Tag(name = "Interno")
public class SeatReservationEndpoint {
    private static final Logger log = LoggerFactory.getLogger(SeatReservationEndpoint.class);

    private final SeatReservationHandler handler;

    public SeatReservationEndpoint(SeatReservationHandler handler) {
        this.handler = handler;
    }

    @PutMapping
    public SeatReservationResponse reserve(@PathVariable UUID reservationId,
                                           @Valid @RequestBody SeatReservationRequest request) {
        ReservedSeat seat = handler.reserve(
                new ReserveSeatCommand(reservationId, request.electionId(), request.municipalityCode()));
        log.info("Seat reserved: reservation={} table={}", reservationId, seat.tableCode());
        return SeatReservationResponse.from(seat);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void release(@PathVariable UUID reservationId) {
        handler.release(reservationId);
        log.info("Seat released: reservation={}", reservationId);
    }
}
