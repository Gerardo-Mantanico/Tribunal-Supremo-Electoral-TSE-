package TSE.empadronamiento.platform.messaging;

import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.UUID;

/** Sobre común de todos los eventos. El identificador es la clave de idempotencia de los consumidores. */
public record EventEnvelope(UUID eventId, String type, int version, Instant occurredAt, String producer,
                            JsonNode data) {
    public EventEnvelope {
        if (eventId == null || type == null || type.isBlank() || version < 1 || occurredAt == null || data == null) {
            throw new IllegalArgumentException("Event envelope is incomplete");
        }
    }
}
