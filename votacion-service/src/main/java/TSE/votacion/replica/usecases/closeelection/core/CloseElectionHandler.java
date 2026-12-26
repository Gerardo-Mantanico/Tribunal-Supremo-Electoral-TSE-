package TSE.votacion.replica.usecases.closeelection.core;

import TSE.votacion.replica.core.port.out.TallyPort;
import TSE.votacion.replica.domain.ReplicatedElection;
import TSE.votacion.replica.domain.ReplicatedElectionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.UUID;

/**
 * Cierra y escruta en una sola transacción. El bloqueo exclusivo espera a que terminen los votos en curso, de modo
 * que el escrutinio los cuenta todos y ninguno puede entrar después.
 */
@Service
public class CloseElectionHandler {
    private final ReplicatedElectionRepository elections;
    private final TallyPort tally;

    public CloseElectionHandler(ReplicatedElectionRepository elections, TallyPort tally) {
        this.elections = elections;
        this.tally = tally;
    }

    @Transactional
    public void execute(UUID electionId, Instant closedAt) {
        ReplicatedElection election = elections.findForUpdate(electionId)
                .orElseThrow(() -> new NoSuchElementException("Election not found: " + electionId));
        if (election.close(closedAt)) {
            elections.updateState(election);
            tally.tally(electionId, closedAt);
        }
    }
}
