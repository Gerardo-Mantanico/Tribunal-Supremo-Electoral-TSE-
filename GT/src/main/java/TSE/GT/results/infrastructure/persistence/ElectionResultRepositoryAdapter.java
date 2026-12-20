package TSE.GT.results.infrastructure.persistence;

import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionSnapshot;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.results.core.moduleapi.ResultsQueryApi;
import TSE.GT.results.core.moduleapi.ResultLineSummary;
import TSE.GT.results.domain.*;
import org.springframework.stereotype.Repository;
import java.util.*;

@Repository
public class ElectionResultRepositoryAdapter implements ElectionResultRepository, ResultsQueryApi {
    private final ElectionResultJpaRepository results;
    private final ResultLineJpaRepository lines;
    private final ElectionQueryApi elections;

    public ElectionResultRepositoryAdapter(ElectionResultJpaRepository results,
                                           ResultLineJpaRepository lines,
                                           ElectionQueryApi elections) {
        this.results = results;
        this.lines = lines;
        this.elections = elections;
    }

    public Optional<ElectionResult> findByElectionId(UUID id) {
        return results.findById(id).map(ElectionResultJpaEntity::toDomain);
    }

    public ElectionResult save(ElectionResult result) {
        return results.save(ElectionResultJpaEntity.fromDomain(result)).toDomain();
    }

    public List<ResultLineSummary> finalResults(UUID id) {
        ElectionSnapshot election = elections.requireById(id);
        if (election.state() != ElectionState.PUBLICADA) {
            throw new IllegalStateException("Final results are only available for a published election");
        }
        ElectionResult result = findByElectionId(id)
                .orElseThrow(() -> new IllegalStateException("Final results are not available"));
        if (result.status() != PublicationStatus.DEFINITIVO) {
            throw new IllegalStateException("Final results have not been published");
        }
        return linesFor(id);
    }

    public List<ResultLineSummary> preliminaryResults(UUID id) {
        ElectionSnapshot election = elections.requireById(id);
        if (election.state() != ElectionState.CERRADA) {
            throw new IllegalStateException("Preliminary results are only available while the election is CERRADA");
        }
        ElectionResult result = findByElectionId(id)
                .orElseThrow(() -> new IllegalStateException("Preliminary results are not available"));
        if (result.status() == PublicationStatus.SIN_PUBLICAR) {
            throw new IllegalStateException("Preliminary results have not been published");
        }
        return linesFor(id);
    }

    private List<ResultLineSummary> linesFor(UUID id) {
        return lines.findByElectionId(id).stream()
                .map(ResultLineJpaEntity::toDomain)
                .map(this::toSummary)
                .toList();
    }

    private ResultLineSummary toSummary(ResultLine line) {
        return new ResultLineSummary(
                line.id(), line.electionId(), line.position(), line.scope(), line.scopeCode(),
                line.candidacyId(), line.candidateLabel(), line.partyLabel(), line.votes(),
                line.totalBallots(), line.percentage());
    }
}
