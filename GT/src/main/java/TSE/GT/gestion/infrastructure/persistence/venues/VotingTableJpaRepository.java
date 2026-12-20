package TSE.GT.gestion.infrastructure.persistence.venues;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VotingTableJpaRepository extends JpaRepository<VotingTableJpaEntity, UUID> {
    Optional<VotingTableJpaEntity> findByCenterIdAndCode(UUID centerId, String code);
    List<VotingTableJpaEntity> findByCenterId(UUID centerId);
    @Query("select t from VotingTableJpaEntity t where t.centerId in (select c.id from CenterJpaEntity c where c.electionId = :electionId)")
    List<VotingTableJpaEntity> findByElectionId(@Param("electionId") UUID electionId);
}
