package TSE.GT.gestion.infrastructure.persistence.venues;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CenterJpaRepository extends JpaRepository<CenterJpaEntity, UUID> {
    Optional<CenterJpaEntity> findByElectionIdAndCode(UUID electionId, String code);
    List<CenterJpaEntity> findByElectionId(UUID electionId);
    boolean existsByElectionIdAndMunicipalityCode(UUID electionId, String municipalityCode);
}
