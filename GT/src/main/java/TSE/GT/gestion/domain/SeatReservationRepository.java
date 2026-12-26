package TSE.GT.gestion.domain;

import java.util.Optional;
import java.util.UUID;

public interface SeatReservationRepository {
    /** Serializa las operaciones sobre un mismo identificador, exista o no todavía, y devuelve su estado. */
    Optional<SeatReservation> lockAndFind(UUID id);

    void save(SeatReservation reservation);
}
