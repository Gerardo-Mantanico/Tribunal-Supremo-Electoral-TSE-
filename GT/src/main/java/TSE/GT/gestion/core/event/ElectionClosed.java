package TSE.GT.gestion.core.event;

import TSE.GT.platform.messaging.EventType;

import java.time.Instant;
import java.util.UUID;

/** EleccionCerrada: detiene la votación y dispara el escrutinio. */
public record ElectionClosed(UUID electionId, Instant closedAt) {
    public static final EventType TYPE = new EventType("EleccionCerrada", 1, "eleccion.cerrada");
}
