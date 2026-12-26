package TSE.votacion.results.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.Optional;
import java.util.UUID;

public interface ElectionResultJpaRepository extends JpaRepository<ElectionResultJpaEntity, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ElectionResultJpaEntity> findByElectionId(UUID electionId);
}
