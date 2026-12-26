package TSE.empadronamiento.core.port.out;

import TSE.empadronamiento.domain.RegistrationElection;

import java.util.Optional;
import java.util.UUID;

public interface ElectionRepository {
    void save(RegistrationElection election);

    Optional<RegistrationElection> findById(UUID id);
}
