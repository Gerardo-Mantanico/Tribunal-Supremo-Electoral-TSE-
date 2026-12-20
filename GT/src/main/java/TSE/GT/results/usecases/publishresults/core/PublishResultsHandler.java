package TSE.GT.results.usecases.publishresults.core;

import TSE.GT.gestion.core.moduleapi.ElectionCommandApi;
import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionSnapshot;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.results.domain.ElectionResult;
import TSE.GT.results.domain.ElectionResultRepository;
import TSE.GT.results.domain.PublicationStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class PublishResultsHandler {
    private final ElectionResultRepository repository;
    private final ElectionQueryApi elections;
    private final ElectionCommandApi electionCommands;
    private final Clock clock;

    public PublishResultsHandler(ElectionResultRepository repository, ElectionQueryApi elections,
                                 ElectionCommandApi electionCommands, Clock clock) {
        this.repository = repository;
        this.elections = elections;
        this.electionCommands = electionCommands;
        this.clock = clock;
    }

    @Transactional
    public ElectionResult preliminary(UUID electionId) {
        ElectionSnapshot election = elections.requireById(electionId);
        if (election.state() != ElectionState.CERRADA) {
            throw new IllegalStateException("Preliminary results can only be published while the election is CERRADA");
        }
        ElectionResult result = required(electionId);
        if (result.status() != PublicationStatus.SIN_PUBLICAR) {
            throw new IllegalStateException("Preliminary results have already been published");
        }
        return repository.save(new ElectionResult(result.electionId(), PublicationStatus.PRELIMINAR,
                result.talliedAt(), clock.instant(), result.finalPublishedAt()));
    }

    @Transactional
    public ElectionResult finalResults(UUID electionId) {
        ElectionSnapshot election = elections.requireById(electionId);
        if (election.state() != ElectionState.CERRADA) {
            throw new IllegalStateException("Final results can only be published while the election is CERRADA");
        }
        ElectionResult result = required(electionId);
        if (result.status() != PublicationStatus.PRELIMINAR) {
            throw new IllegalStateException("Preliminary results must be published first");
        }
        ElectionResult saved = repository.save(new ElectionResult(result.electionId(), PublicationStatus.DEFINITIVO,
                result.talliedAt(), result.preliminaryPublishedAt(), clock.instant()));
        electionCommands.markPublished(electionId);
        return saved;
    }

    private ElectionResult required(UUID id) {
        return repository.findByElectionId(id)
                .orElseThrow(() -> new NoSuchElementException("Results not found"));
    }
}
