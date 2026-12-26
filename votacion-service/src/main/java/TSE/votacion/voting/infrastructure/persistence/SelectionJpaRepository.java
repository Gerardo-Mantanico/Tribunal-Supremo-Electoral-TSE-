package TSE.votacion.voting.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface SelectionJpaRepository extends JpaRepository<SelectionJpaEntity, SelectionJpaEntity.Key> {
    List<SelectionJpaEntity> findByBallotIdIn(Collection<UUID> ballotIds);
}
