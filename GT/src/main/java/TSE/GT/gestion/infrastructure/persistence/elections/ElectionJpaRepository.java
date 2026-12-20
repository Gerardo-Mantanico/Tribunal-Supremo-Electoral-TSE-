package TSE.GT.gestion.infrastructure.persistence.elections;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ElectionJpaRepository extends JpaRepository<ElectionJpaEntity, UUID> {
    Optional<ElectionJpaEntity> findByCode(String code);

    Optional<ElectionJpaEntity> findFirstByStateNot(TSE.GT.gestion.core.moduleapi.ElectionState state);
}
