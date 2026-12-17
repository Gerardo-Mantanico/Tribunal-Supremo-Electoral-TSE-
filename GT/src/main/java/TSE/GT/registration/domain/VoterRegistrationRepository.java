package TSE.GT.registration.domain;

import java.util.Optional;
import java.util.UUID;

public interface VoterRegistrationRepository {
    Optional<VoterRegistration> findByCitizenAndElection(String cui, UUID electionId);

    VoterRegistration save(VoterRegistration registration);
}
