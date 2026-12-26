package TSE.votacion.replica.usecases.importelection.core;

import TSE.votacion.replica.domain.ElectionCatalog;
import TSE.votacion.replica.domain.ReplicatedElection;
import TSE.votacion.replica.domain.ReplicatedElectionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ImportElectionHandler {
    private final ReplicatedElectionRepository elections;

    public ImportElectionHandler(ReplicatedElectionRepository elections) {
        this.elections = elections;
    }

    @Transactional
    public void execute(ReplicatedElection election, ElectionCatalog catalog) {
        elections.addIfAbsent(election, catalog);
    }
}
