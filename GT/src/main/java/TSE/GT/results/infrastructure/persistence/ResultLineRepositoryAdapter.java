package TSE.GT.results.infrastructure.persistence;

import TSE.GT.results.domain.ResultLine;
import TSE.GT.results.domain.ResultLineRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public class ResultLineRepositoryAdapter implements ResultLineRepository {
    private final ResultLineJpaRepository repository;

    public ResultLineRepositoryAdapter(ResultLineJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public List<ResultLine> findByElectionId(UUID electionId) {
        return repository.findByElectionId(electionId).stream().map(ResultLineJpaEntity::toDomain).toList();
    }

    @Override
    public void replaceForElection(UUID electionId, List<ResultLine> lines) {
        repository.deleteAll(repository.findByElectionId(electionId));
        repository.saveAll(lines.stream().map(ResultLineJpaEntity::fromDomain).toList());
    }
}
