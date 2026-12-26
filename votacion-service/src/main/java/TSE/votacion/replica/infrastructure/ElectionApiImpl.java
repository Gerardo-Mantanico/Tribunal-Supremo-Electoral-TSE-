package TSE.votacion.replica.infrastructure;

import TSE.votacion.replica.core.moduleapi.ElectionCommandApi;
import TSE.votacion.replica.core.moduleapi.ElectionQueryApi;
import TSE.votacion.replica.core.moduleapi.ElectionSnapshot;
import TSE.votacion.replica.domain.ReplicatedElection;
import TSE.votacion.replica.domain.ReplicatedElectionRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

@Component
public class ElectionApiImpl implements ElectionQueryApi, ElectionCommandApi {
    private final ReplicatedElectionRepository elections;

    public ElectionApiImpl(ReplicatedElectionRepository elections) {
        this.elections = elections;
    }

    @Override
    public ElectionSnapshot requireById(UUID electionId) {
        return snapshot(required(elections.find(electionId)));
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public ElectionSnapshot requireHoldingClose(UUID electionId) {
        return snapshot(required(elections.findForShare(electionId)));
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void markPublished(UUID electionId) {
        ReplicatedElection election = required(elections.findForUpdate(electionId));
        if (election.publish()) {
            elections.updateState(election);
        }
    }

    private static ReplicatedElection required(Optional<ReplicatedElection> election) {
        return election.orElseThrow(() -> new NoSuchElementException("Election not found"));
    }

    private static ElectionSnapshot snapshot(ReplicatedElection election) {
        return new ElectionSnapshot(election.id(), election.code(), election.name(), election.registrationDeadline(),
                election.votingStart(), election.votingEnd(), election.state());
    }
}
