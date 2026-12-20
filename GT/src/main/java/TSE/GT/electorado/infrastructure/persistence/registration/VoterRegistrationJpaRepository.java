package TSE.GT.electorado.infrastructure.persistence.registration;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VoterRegistrationJpaRepository extends JpaRepository<VoterRegistrationJpaEntity, UUID> {
    Optional<VoterRegistrationJpaEntity> findByCitizenCuiAndElectionId(String citizenCui, UUID electionId);

    long countByElectionId(UUID electionId);

    @Query("select r.departmentCode, count(r) from VoterRegistrationJpaEntity r where r.electionId = :electionId group by r.departmentCode")
    List<Object[]> countByDepartment(@Param("electionId") UUID electionId);

    @Query("select r.municipalityCode, count(r) from VoterRegistrationJpaEntity r where r.electionId = :electionId group by r.municipalityCode")
    List<Object[]> countByMunicipality(@Param("electionId") UUID electionId);
}
