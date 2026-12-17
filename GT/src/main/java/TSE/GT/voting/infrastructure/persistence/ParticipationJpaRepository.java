package TSE.GT.voting.infrastructure.persistence;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
public interface ParticipationJpaRepository extends JpaRepository<ParticipationJpaEntity, ParticipationJpaEntity.Key> {
    long countByElectionId(UUID electionId);
}
