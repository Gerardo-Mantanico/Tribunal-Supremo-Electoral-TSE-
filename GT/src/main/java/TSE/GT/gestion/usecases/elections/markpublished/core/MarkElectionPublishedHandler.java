package TSE.GT.gestion.usecases.elections.markpublished.core;

import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.gestion.domain.Election;
import TSE.GT.gestion.domain.ElectionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** Votación publicó los resultados definitivos: la elección pasa a PUBLICADA. Repetirlo no tiene efecto. */
@Service
public class MarkElectionPublishedHandler {
    private final ElectionRepository elections;

    public MarkElectionPublishedHandler(ElectionRepository elections) {
        this.elections = elections;
    }

    @Transactional
    public void execute(UUID electionId) {
        Election election = elections.findById(electionId)
                .orElseThrow(() -> new IllegalArgumentException("Election was not found"));
        if (election.state() != ElectionState.PUBLICADA) {
            elections.save(election.publish());
        }
    }
}
