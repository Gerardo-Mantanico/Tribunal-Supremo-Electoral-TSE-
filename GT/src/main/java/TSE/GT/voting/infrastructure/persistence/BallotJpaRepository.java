package TSE.GT.voting.infrastructure.persistence;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
public interface BallotJpaRepository extends JpaRepository<BallotJpaEntity, UUID> { long countByElectionId(UUID electionId); }
