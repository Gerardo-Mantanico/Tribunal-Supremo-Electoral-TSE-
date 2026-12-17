package TSE.GT.results.features.publishresults;

import TSE.GT.results.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.UUID;
import java.util.NoSuchElementException;

@Service
public class PublishResultsHandler {
    private final ElectionResultRepository repository;
    public PublishResultsHandler(ElectionResultRepository repository) { this.repository=repository; }
    @Transactional public ElectionResult preliminary(UUID electionId) { ElectionResult r=required(electionId); if(r.status()!=PublicationStatus.SIN_PUBLICAR) throw new IllegalStateException("Results are not unpublished"); return repository.save(new ElectionResult(r.electionId(),PublicationStatus.PRELIMINAR,r.talliedAt(),Instant.now(),r.finalPublishedAt())); }
    @Transactional public ElectionResult finalResults(UUID electionId) { ElectionResult r=required(electionId); if(r.status()!=PublicationStatus.PRELIMINAR) throw new IllegalStateException("Preliminary results must be published first"); return repository.save(new ElectionResult(r.electionId(),PublicationStatus.DEFINITIVO,r.talliedAt(),r.preliminaryPublishedAt(),Instant.now())); }
    private ElectionResult required(UUID id) { return repository.findByElectionId(id).orElseThrow(() -> new NoSuchElementException("Results not found")); }
}
