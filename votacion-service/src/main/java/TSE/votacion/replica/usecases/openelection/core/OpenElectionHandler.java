package TSE.votacion.replica.usecases.openelection.core;

import TSE.votacion.replica.domain.ReplicatedElection;
import TSE.votacion.replica.domain.ReplicatedElectionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class OpenElectionHandler {
    private final ReplicatedElectionRepository elections;

    public OpenElectionHandler(ReplicatedElectionRepository elections) {
        this.elections = elections;
    }

    @Transactional
    public void execute(UUID electionId, Instant openedAt) {
        ReplicatedElection election = elections.findForUpdate(electionId)
                .orElseThrow(() -> new NoSuchElementException("Election not found: " + electionId));
        if (election.open(openedAt)) {
            elections.updateState(election);
        }
    }
}
