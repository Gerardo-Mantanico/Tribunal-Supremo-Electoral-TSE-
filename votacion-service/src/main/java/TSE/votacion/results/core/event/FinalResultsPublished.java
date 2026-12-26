package TSE.votacion.results.core.event;

import TSE.votacion.platform.messaging.EventType;

import java.time.Instant;
import java.util.UUID;

/** Los resultados definitivos ya son públicos; el monolito lo usa para dar la elección por PUBLICADA. */
public record FinalResultsPublished(UUID electionId, Instant publishedAt) {
    public static final EventType TYPE =
            new EventType("ResultadosDefinitivosPublicados", 1, "resultados.definitivos-publicados");
}
