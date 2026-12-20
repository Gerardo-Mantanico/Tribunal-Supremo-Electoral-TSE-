package TSE.GT.gestion.usecases.elections.getelection.core;

import TSE.GT.gestion.domain.Election;
import TSE.GT.gestion.domain.ElectionRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class GetElectionHandler {
    private final ElectionRepository elections;

    public GetElectionHandler(ElectionRepository elections) {
        this.elections = elections;
    }

    public Election execute(UUID electionId) {
        return elections.findById(electionId)
                .orElseThrow(() -> new IllegalArgumentException("Election was not found"));
    }
}
