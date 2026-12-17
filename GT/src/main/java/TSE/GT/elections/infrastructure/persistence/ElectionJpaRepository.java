package TSE.GT.elections.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ElectionJpaRepository extends JpaRepository<ElectionJpaEntity, UUID> {
    Optional<ElectionJpaEntity> findByCode(String code);
}
