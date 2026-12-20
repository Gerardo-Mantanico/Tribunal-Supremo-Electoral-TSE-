package TSE.GT.gestion.infrastructure.persistence.parties;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface PartyReviewJpaRepository extends JpaRepository<PartyReviewJpaEntity, UUID> {
    List<PartyReviewJpaEntity> findByPartyIdOrderByAtAsc(UUID partyId);
}
