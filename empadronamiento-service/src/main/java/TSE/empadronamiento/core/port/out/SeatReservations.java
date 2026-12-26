package TSE.empadronamiento.core.port.out;

import TSE.empadronamiento.domain.MunicipalityCode;
import TSE.empadronamiento.domain.Seat;

import java.util.UUID;

/** Cupo de las mesas, cuyo dueño es el monolito. Ambas operaciones pueden repetirse sin efecto adicional. */
public interface SeatReservations {
    /**
     * Lanza {@link RejectedException} si el monolito contestó que no hay lugar, y ServiceUnavailableException si no
     * se sabe si llegó a reservarlo.
     */
    Seat reserve(UUID reservationId, UUID electionId, MunicipalityCode municipality);

    void release(UUID reservationId);

    class RejectedException extends RuntimeException {
        public RejectedException(String reason) {
            super(reason);
        }
    }
}
