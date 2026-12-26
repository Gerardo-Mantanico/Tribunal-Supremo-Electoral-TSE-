package TSE.votacion.results.infrastructure.persistence;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;
public interface ResultLineJpaRepository extends JpaRepository<ResultLineJpaEntity, UUID> { List<ResultLineJpaEntity> findByElectionId(UUID electionId); }
