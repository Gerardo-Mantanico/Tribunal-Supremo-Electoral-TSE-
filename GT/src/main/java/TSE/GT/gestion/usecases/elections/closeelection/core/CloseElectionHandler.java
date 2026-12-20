package TSE.GT.gestion.usecases.elections.closeelection.core;

import TSE.GT.gestion.domain.Election;
import TSE.GT.gestion.domain.ElectionRepository;
import TSE.GT.gestion.core.port.out.TallyPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class CloseElectionHandler {
    private final ElectionRepository elections;
    private final TallyPort tally;
    private final Clock clock;

    public CloseElectionHandler(ElectionRepository elections, TallyPort tally, Clock clock) {
        this.elections = elections;
        this.tally = tally;
        this.clock = clock;
    }

    @Transactional
    public Election execute(UUID electionId) {
        Election election = elections.findById(electionId)
                .orElseThrow(() -> new IllegalArgumentException("Election was not found"));
        Instant now = clock.instant();
        Election closed = election.close(now);
        Election saved = elections.save(closed);
        tally.tally(electionId, now);
        return saved;
    }
}
