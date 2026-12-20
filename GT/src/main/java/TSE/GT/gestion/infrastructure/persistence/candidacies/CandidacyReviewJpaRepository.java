package TSE.GT.gestion.infrastructure.persistence.candidacies;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface CandidacyReviewJpaRepository extends JpaRepository<CandidacyReviewJpaEntity, UUID> {
    List<CandidacyReviewJpaEntity> findByCandidacyIdOrderByAtAsc(UUID candidacyId);
}
