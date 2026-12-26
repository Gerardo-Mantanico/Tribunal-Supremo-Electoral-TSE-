package TSE.GT.gestion.usecases.venues.seatreservations.http;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record SeatReservationRequest(@NotNull UUID electionId, @NotBlank @Size(max = 6) String municipalityCode) {
}
