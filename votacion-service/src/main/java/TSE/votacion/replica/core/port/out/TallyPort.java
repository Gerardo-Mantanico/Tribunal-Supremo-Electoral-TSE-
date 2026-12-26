package TSE.votacion.replica.core.port.out;

import java.time.Instant;
import java.util.UUID;

/** Escrutinio que se ejecuta dentro de la misma transacción que cierra la elección. */
public interface TallyPort {
    void tally(UUID electionId, Instant talliedAt);
}
