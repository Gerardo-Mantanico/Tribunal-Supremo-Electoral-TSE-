package TSE.GT.gestion.infrastructure.adapters.elections;

import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionSnapshot;
import TSE.GT.gestion.domain.Election;
import TSE.GT.gestion.domain.ElectionRepository;
import TSE.GT.gestion.core.moduleapi.ElectionState;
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
    public ElectionSnapshot requireById(UUID electionId) {
        Election election = elections.findById(electionId)
                .orElseThrow(() -> new IllegalArgumentException("Election was not found"));
        return new ElectionSnapshot(election.id(), election.code(), election.name(), election.partyDeadline(),
                election.candidacyDeadline(), election.registrationDeadline(), election.votingStart(),
                election.votingEnd(), election.state(), election.version());
    }

    @Override
    public void requireState(UUID electionId, ElectionState state, Instant now) {
        ElectionSnapshot election = requireById(electionId);
        if (election.state() != state) {
            throw new IllegalStateException("Election is not in the required state");
        }
    }
}
