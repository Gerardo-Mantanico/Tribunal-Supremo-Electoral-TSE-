package TSE.votacion.replica.core.moduleapi;

import java.util.UUID;

public interface ElectionQueryApi {
    ElectionSnapshot requireById(UUID electionId);

    /**
     * Lee la elección e impide que se cierre hasta que termine la transacción en curso. Varios votos pueden tener
     * este bloqueo a la vez; el cierre espera a todos y, a partir de ahí, ningún voto nuevo entra.
     */
    ElectionSnapshot requireHoldingClose(UUID electionId);
}
