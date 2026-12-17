package TSE.GT.elections.domain;

import java.util.Optional;
import java.util.UUID;

public interface ElectionRepository {
    Election save(Election election);

    Optional<Election> findByCode(String code);

    Optional<Election> findById(UUID id);
}
