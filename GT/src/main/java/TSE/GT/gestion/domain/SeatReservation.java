package TSE.GT.gestion.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * Lugar tomado por una SAGA de empadronamiento. Su identificador lo elige quien reserva (es el de la SAGA), así
 * que repetir una reserva o una liberación no cambia el resultado. Una vez liberada no puede volver a usarse.
 */
public record SeatReservation(UUID id, UUID electionId, String municipalityCode, UUID tableId, Status status,
                              Instant reservedAt, Instant releasedAt) {
    public enum Status { RESERVADA, LIBERADA }

    public SeatReservation {
        if (id == null || status == null || (status == Status.RESERVADA && (tableId == null || electionId == null))) {
            throw new IllegalArgumentException("Seat reservation is incomplete");
        }
    }

    public static SeatReservation on(TableOccupancy table, UUID id, Instant now) {
        return new SeatReservation(id, table.electionId(), table.municipalityCode(), table.tableId(),
                Status.RESERVADA, now, null);
    }

    /**
     * Liberación que llegó antes que su reserva (la reserva quedó en duda por un timeout). Queda registrada para
     * que la reserva retrasada se rechace y no ocupe un lugar que nadie usará.
     */
    public static SeatReservation releasedBeforeReserving(UUID id, Instant now) {
        return new SeatReservation(id, null, null, null, Status.LIBERADA, null, now);
    }

    public boolean isReleased() {
        return status == Status.LIBERADA;
    }

    public SeatReservation release(Instant now) {
        if (isReleased()) {
            throw new IllegalStateException("The seat reservation was already released");
        }
        return new SeatReservation(id, electionId, municipalityCode, tableId, Status.LIBERADA, reservedAt, now);
    }

    /** Verifica que una repetición pida lo mismo que la reserva original. */
    public void requireSameRequest(UUID requestedElection, String requestedMunicipality) {
        if (isReleased()) {
            throw new IllegalStateException("The seat reservation was already released and cannot be used again");
        }
        if (!electionId.equals(requestedElection) || !municipalityCode.equals(requestedMunicipality)) {
            throw new IllegalStateException("The seat reservation id was already used for a different request");
        }
    }
}
