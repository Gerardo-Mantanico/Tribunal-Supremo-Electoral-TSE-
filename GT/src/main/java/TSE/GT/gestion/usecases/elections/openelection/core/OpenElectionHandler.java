package TSE.GT.gestion.usecases.elections.openelection.core;

import TSE.GT.gestion.core.event.ElectionOpened;
import TSE.GT.gestion.domain.Election;
import TSE.GT.platform.messaging.EventPublisher;
import TSE.GT.gestion.domain.ElectionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class OpenElectionHandler {
    private final ElectionRepository elections;
    private final EventPublisher events;
    private final Clock clock;

    public OpenElectionHandler(ElectionRepository elections, EventPublisher events, Clock clock) {
        this.elections = elections;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public Election execute(UUID electionId) {
        Election election = elections.findById(electionId)
                .orElseThrow(() -> new IllegalArgumentException("Election was not found"));
        Instant now = clock.instant();
        Election opened = elections.save(election.open(now));
        events.publish(ElectionOpened.TYPE, new ElectionOpened(electionId, now));
        return opened;
    }
}
