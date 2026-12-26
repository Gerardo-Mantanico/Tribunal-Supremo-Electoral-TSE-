package TSE.votacion.results.usecases.publishresults.core;

import TSE.votacion.platform.messaging.EventPublisher;
import TSE.votacion.replica.core.moduleapi.ElectionCommandApi;
import TSE.votacion.replica.core.moduleapi.ElectionQueryApi;
import TSE.votacion.replica.core.moduleapi.ElectionState;
import TSE.votacion.results.core.event.FinalResultsPublished;
import TSE.votacion.results.domain.ElectionResult;
import TSE.votacion.results.domain.ElectionResultRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.UUID;

/** Votación decide cuándo se publican sus resultados; al monolito solo se le avisa con un evento. */
@Service
public class PublishResultsHandler {
    private final ElectionResultRepository repository;
    private final ElectionQueryApi elections;
    private final ElectionCommandApi electionCommands;
    private final EventPublisher events;
    private final Clock clock;

    public PublishResultsHandler(ElectionResultRepository repository, ElectionQueryApi elections,
                                 ElectionCommandApi electionCommands, EventPublisher events, Clock clock) {
        this.repository = repository;
        this.elections = elections;
        this.electionCommands = electionCommands;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public ElectionResult preliminary(UUID electionId) {
        return repository.save(resultOfClosed(electionId).publishPreliminary(clock.instant()));
    }

    @Transactional
    public ElectionResult finalResults(UUID electionId) {
        Instant now = clock.instant();
        ElectionResult published = repository.save(resultOfClosed(electionId).publishFinal(now));
        electionCommands.markPublished(electionId);
        events.publish(FinalResultsPublished.TYPE, new FinalResultsPublished(electionId, now));
        return published;
    }

    private ElectionResult resultOfClosed(UUID electionId) {
        if (elections.requireById(electionId).state() != ElectionState.CERRADA) {
            throw new IllegalStateException("Results can only be published while the election is CERRADA");
        }
        return repository.findForUpdate(electionId)
                .orElseThrow(() -> new NoSuchElementException("Results not found"));
    }
}
