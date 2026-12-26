package TSE.empadronamiento.core.port.out;

import TSE.empadronamiento.domain.Cui;
import TSE.empadronamiento.domain.RegistrationSaga;
import TSE.empadronamiento.domain.SagaState;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SagaRepository {
    /** Guarda una SAGA nueva; falla si el ciudadano ya tiene otra en curso para esa elección. */
    void add(RegistrationSaga saga);

    /**
     * Guarda el avance y devuelve la SAGA con su nueva versión. Falla si otro proceso la modificó antes: así la
     * recuperación y la ejecución original nunca avanzan las dos.
     */
    RegistrationSaga update(RegistrationSaga saga);

    Optional<RegistrationSaga> findById(UUID id);

    Optional<RegistrationSaga> findActive(UUID electionId, Cui citizen);

    List<RegistrationSaga> search(UUID electionId, Cui citizen, SagaState state, int page, int size);

    long count(UUID electionId, Cui citizen, SagaState state);

    /** Sin terminar y sin cambios desde el instante indicado. */
    List<UUID> findStalled(Instant updatedBefore, int limit);
}
