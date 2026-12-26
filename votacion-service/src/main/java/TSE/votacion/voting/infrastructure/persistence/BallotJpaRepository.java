package TSE.votacion.voting.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;

public interface BallotJpaRepository extends JpaRepository<BallotJpaEntity, UUID> {
    long countByElectionId(UUID electionId);

    List<BallotJpaEntity> findByElectionId(UUID electionId);

    @Query("select b.municipalityCode, count(b) from BallotJpaEntity b where b.electionId = :electionId group by b.municipalityCode")
    List<Object[]> countByMunicipality(@Param("electionId") UUID electionId);
}
