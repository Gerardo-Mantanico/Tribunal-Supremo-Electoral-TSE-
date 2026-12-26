package TSE.GT.gestion.usecases.venues.seatreservations.core;

import java.util.UUID;

public record ReserveSeatCommand(UUID reservationId, UUID electionId, String municipalityCode) {
}
