package TSE.GT.gestion.infrastructure.adapters.elections;

import TSE.GT.gestion.core.moduleapi.ElectionCommandApi;
import TSE.GT.gestion.domain.Election;
import TSE.GT.gestion.domain.ElectionRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class ElectionCommandApiImpl implements ElectionCommandApi {
    private final ElectionRepository elections;

    public ElectionCommandApiImpl(ElectionRepository elections) {
        this.elections = elections;
    }

    @Override
    public void markPublished(UUID electionId) {
        Election election = elections.findById(electionId)
                .orElseThrow(() -> new IllegalArgumentException("Election was not found"));
        elections.save(election.publish());
    }
}
