package TSE.GT.electorado.core.port.out;

import TSE.GT.electorado.domain.VoterRegistration;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

public interface VoterRegistrationRepository {
    Optional<VoterRegistration> findByCitizenAndElection(String cui, UUID electionId);

    VoterRegistration save(VoterRegistration registration);

    long countByElection(UUID electionId);

    Map<String, Long> countByDepartment(UUID electionId);

    Map<String, Long> countByMunicipality(UUID electionId);
}
