package TSE.GT.voting.infrastructure.persistence;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
public interface SelectionJpaRepository extends JpaRepository<SelectionJpaEntity, SelectionJpaEntity.Key> { }
