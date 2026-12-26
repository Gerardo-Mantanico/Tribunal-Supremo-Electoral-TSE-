package TSE.GT.gestion.usecases.venues.seatreservations.http;

import TSE.GT.gestion.usecases.venues.seatreservations.core.ReserveSeatCommand;
import TSE.GT.gestion.usecases.venues.seatreservations.core.SeatReservationHandler;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
    private final SeatReservationHandler handler;

    public SeatReservationEndpoint(SeatReservationHandler handler) {
        this.handler = handler;
    }

    @PutMapping
    public SeatReservationResponse reserve(@PathVariable UUID reservationId,
                                           @Valid @RequestBody SeatReservationRequest request) {
        return SeatReservationResponse.from(handler.reserve(
                new ReserveSeatCommand(reservationId, request.electionId(), request.municipalityCode())));
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void release(@PathVariable UUID reservationId) {
        handler.release(reservationId);
    }
}
