package TSE.GT.registration.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface VoterRegistrationJpaRepository extends JpaRepository<VoterRegistrationJpaEntity, UUID> {
    Optional<VoterRegistrationJpaEntity> findByCitizenCuiAndElectionId(String citizenCui, UUID electionId);
}
