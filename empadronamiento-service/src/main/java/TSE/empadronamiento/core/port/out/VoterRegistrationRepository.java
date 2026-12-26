package TSE.empadronamiento.core.port.out;

import TSE.empadronamiento.domain.Cui;
import TSE.empadronamiento.domain.VoterRegistration;

import java.util.Optional;
import java.util.UUID;

public interface VoterRegistrationRepository {
    void add(VoterRegistration registration);

    Optional<VoterRegistration> find(UUID electionId, Cui citizen);
}
