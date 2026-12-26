package TSE.votacion.replica.domain;

import java.util.Optional;
import java.util.UUID;

public interface ReplicatedElectionRepository {
    /** @return {@code false} si la elección ya estaba en la copia local */
    boolean addIfAbsent(ReplicatedElection election, ElectionCatalog catalog);

    Optional<ReplicatedElection> find(UUID electionId);

    /** Bloqueo compartido: impide el cierre mientras dure la transacción. */
    Optional<ReplicatedElection> findForShare(UUID electionId);

    /** Bloqueo exclusivo: espera a los votos en curso y detiene a los siguientes. */
    Optional<ReplicatedElection> findForUpdate(UUID electionId);

    void updateState(ReplicatedElection election);
}
