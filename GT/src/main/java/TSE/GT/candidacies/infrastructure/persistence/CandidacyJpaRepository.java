package TSE.GT.candidacies.infrastructure.persistence;

import TSE.GT.candidacies.domain.Candidacy;
import TSE.GT.candidacies.domain.Position;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface CandidacyJpaRepository extends JpaRepository<CandidacyJpaEntity, UUID> {
    List<CandidacyJpaEntity> findByElectionId(UUID electionId);
    boolean existsByElectionIdAndCandidateCuiAndStatusNot(UUID electionId, String cui, Candidacy.Status status);
}
