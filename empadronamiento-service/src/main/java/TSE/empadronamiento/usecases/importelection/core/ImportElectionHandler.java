package TSE.empadronamiento.usecases.importelection.core;

import TSE.empadronamiento.core.port.out.ElectionRepository;
import TSE.empadronamiento.domain.RegistrationElection;
import org.springframework.stereotype.Service;

/** Guarda la copia local de una elección recién programada. */
@Service
public class ImportElectionHandler {
    private final ElectionRepository elections;

    public ImportElectionHandler(ElectionRepository elections) {
        this.elections = elections;
    }

    public void execute(RegistrationElection election) {
        elections.save(election);
    }
}
