package TSE.empadronamiento.core.port.out;

import TSE.empadronamiento.domain.MunicipalityCode;
import TSE.empadronamiento.domain.Seat;

import java.util.UUID;

/** Cupo de las mesas, cuyo dueño es el monolito. Ambas operaciones pueden repetirse sin efecto adicional. */
public interface SeatReservations {
    /**
     * Lanza {@link RejectedException} si el monolito rechazó la reserva, y ServiceUnavailableException si no se sabe
     * si llegó a hacerla.
     */
    Seat reserve(UUID reservationId, UUID electionId, MunicipalityCode municipality);

    void release(UUID reservationId);

    class RejectedException extends RuntimeException {
        private final boolean seatMayBeTaken;

        /** @param seatMayBeTaken si un intento anterior quedó sin respuesta y todavía podría atenderse */
        public RejectedException(String reason, boolean seatMayBeTaken) {
            super(reason);
            this.seatMayBeTaken = seatMayBeTaken;
        }

        public boolean seatMayBeTaken() {
            return seatMayBeTaken;
        }
    }
}
