package TSE.GT.gestion.infrastructure.persistence.parties;

import TSE.GT.gestion.domain.PartyReview;
import TSE.GT.gestion.domain.PartyReviewRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public class PartyReviewRepositoryAdapter implements PartyReviewRepository {
    private final PartyReviewJpaRepository repository;

    public PartyReviewRepositoryAdapter(PartyReviewJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public PartyReview save(PartyReview review) {
        return repository.save(PartyReviewJpaEntity.fromDomain(review)).toDomain();
    }

    @Override
    public List<PartyReview> findByPartyId(UUID partyId) {
        return repository.findByPartyIdOrderByAtAsc(partyId).stream().map(PartyReviewJpaEntity::toDomain).toList();
    }
}
