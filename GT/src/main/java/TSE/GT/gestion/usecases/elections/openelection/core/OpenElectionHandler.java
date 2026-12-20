package TSE.GT.gestion.usecases.elections.openelection.core;

import TSE.GT.gestion.domain.Election;
import TSE.GT.gestion.domain.ElectionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.UUID;

@Service
public class OpenElectionHandler {
    private final ElectionRepository elections;
    private final Clock clock;

    public OpenElectionHandler(ElectionRepository elections, Clock clock) {
        this.elections = elections;
        this.clock = clock;
    }

    @Transactional
    public Election execute(UUID electionId) {
        Election election = elections.findById(electionId)
                .orElseThrow(() -> new IllegalArgumentException("Election was not found"));
        Election opened = election.open(clock.instant());
        return elections.save(opened);
    }
}
