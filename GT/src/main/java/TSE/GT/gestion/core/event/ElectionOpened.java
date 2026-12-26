package TSE.GT.gestion.core.event;

import TSE.GT.platform.messaging.EventType;

import java.time.Instant;
import java.util.UUID;

/** EleccionAbierta: habilita la votación. */
public record ElectionOpened(UUID electionId, Instant openedAt) {
    public static final EventType TYPE = new EventType("EleccionAbierta", 1, "eleccion.abierta");
}
