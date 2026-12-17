package TSE.GT.elections.infrastructure;

import TSE.GT.elections.api.ElectionQueryApi;
import TSE.GT.elections.domain.Election;
import TSE.GT.elections.domain.ElectionRepository;
import TSE.GT.elections.domain.ElectionState;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class ElectionQueryApiImpl implements ElectionQueryApi {
    private final ElectionRepository elections;

    public ElectionQueryApiImpl(ElectionRepository elections) {
        this.elections = elections;
    }

    @Override
    public Election requireById(UUID electionId) {
        return elections.findById(electionId)
                .orElseThrow(() -> new IllegalArgumentException("Election was not found"));
    }

    @Override
    public void requireState(UUID electionId, ElectionState state, Instant now) {
        Election election = requireById(electionId);
        if (election.state() != state) {
            throw new IllegalStateException("Election is not in the required state");
        }
    }
}
