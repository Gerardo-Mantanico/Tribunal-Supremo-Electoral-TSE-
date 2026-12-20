package TSE.GT.electorado.infrastructure.persistence.registration;

import TSE.GT.electorado.domain.VoterRegistration;
import TSE.GT.electorado.core.port.out.VoterRegistrationRepository;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Repository
public class VoterRegistrationRepositoryAdapter implements VoterRegistrationRepository {
    private final VoterRegistrationJpaRepository repository;

    public VoterRegistrationRepositoryAdapter(VoterRegistrationJpaRepository repository) {
        this.repository = repository;
    }

    public Optional<VoterRegistration> findByCitizenAndElection(String cui, UUID electionId) {
        return repository.findByCitizenCuiAndElectionId(cui, electionId).map(VoterRegistrationJpaEntity::toDomain);
    }

    public VoterRegistration save(VoterRegistration value) {
        return repository.save(VoterRegistrationJpaEntity.fromDomain(value)).toDomain();
    }

    public long countByElection(UUID electionId) {
        return repository.countByElectionId(electionId);
    }

    public Map<String, Long> countByDepartment(UUID electionId) {
        return toMap(repository.countByDepartment(electionId));
    }

    public Map<String, Long> countByMunicipality(UUID electionId) {
        return toMap(repository.countByMunicipality(electionId));
    }

    private static Map<String, Long> toMap(List<Object[]> rows) {
        Map<String, Long> result = new LinkedHashMap<>();
        for (Object[] row : rows) {
            result.put((String) row[0], ((Number) row[1]).longValue());
        }
        return result;
    }
}
