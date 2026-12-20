package TSE.GT.gestion.infrastructure.persistence.candidacies;

import TSE.GT.gestion.domain.CandidacyReview;
import TSE.GT.gestion.domain.CandidacyReviewRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public class CandidacyReviewRepositoryAdapter implements CandidacyReviewRepository {
    private final CandidacyReviewJpaRepository repository;

    public CandidacyReviewRepositoryAdapter(CandidacyReviewJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public CandidacyReview save(CandidacyReview review) {
        return repository.save(CandidacyReviewJpaEntity.fromDomain(review)).toDomain();
    }

    @Override
    public List<CandidacyReview> findByCandidacyId(UUID candidacyId) {
        return repository.findByCandidacyIdOrderByAtAsc(candidacyId).stream().map(CandidacyReviewJpaEntity::toDomain).toList();
    }
}
