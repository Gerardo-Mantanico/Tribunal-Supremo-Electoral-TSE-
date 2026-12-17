package TSE.GT.results.infrastructure.persistence;

import TSE.GT.results.api.ResultsQueryApi;
import TSE.GT.results.domain.*;
import org.springframework.stereotype.Repository;
import java.util.*;

@Repository
public class ElectionResultRepositoryAdapter implements ElectionResultRepository, ResultsQueryApi {
    private final ElectionResultJpaRepository results;
    private final ResultLineJpaRepository lines;
    public ElectionResultRepositoryAdapter(ElectionResultJpaRepository results, ResultLineJpaRepository lines) { this.results=results; this.lines=lines; }
    public Optional<ElectionResult> findByElectionId(UUID id) { return results.findById(id).map(ElectionResultJpaEntity::toDomain); }
    public ElectionResult save(ElectionResult result) { return results.save(ElectionResultJpaEntity.fromDomain(result)).toDomain(); }
    public List<ResultLine> finalResults(UUID id) { return lines.findByElectionId(id).stream().map(ResultLineJpaEntity::toDomain).toList(); }
}
