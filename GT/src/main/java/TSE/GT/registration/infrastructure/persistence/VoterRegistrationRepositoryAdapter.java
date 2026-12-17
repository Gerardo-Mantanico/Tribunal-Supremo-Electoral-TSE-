package TSE.GT.registration.infrastructure.persistence;

import TSE.GT.registration.domain.VoterRegistration;
import TSE.GT.registration.domain.VoterRegistrationRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public class VoterRegistrationRepositoryAdapter implements VoterRegistrationRepository {
    private final VoterRegistrationJpaRepository repository;
    public VoterRegistrationRepositoryAdapter(VoterRegistrationJpaRepository repository) { this.repository = repository; }
    public Optional<VoterRegistration> findByCitizenAndElection(String cui, UUID electionId) {
        return repository.findByCitizenCuiAndElectionId(cui, electionId).map(VoterRegistrationJpaEntity::toDomain);
    }
    public VoterRegistration save(VoterRegistration value) {
        return repository.save(VoterRegistrationJpaEntity.fromDomain(value)).toDomain();
    }
}
