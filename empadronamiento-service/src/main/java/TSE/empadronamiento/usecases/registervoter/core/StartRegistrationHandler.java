package TSE.empadronamiento.usecases.registervoter.core;

import TSE.empadronamiento.core.port.out.ElectionRepository;
import TSE.empadronamiento.core.port.out.SagaRepository;
import TSE.empadronamiento.core.port.out.VoterRegistrationRepository;
import TSE.empadronamiento.domain.Cui;
import TSE.empadronamiento.domain.RegistrationSaga;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

/** Paso 1 de la SAGA: elección programada, fecha límite vigente y ciudadano sin otro empadronamiento. */
@Service
public class StartRegistrationHandler {
    private final ElectionRepository elections;
    private final VoterRegistrationRepository registrations;
    private final SagaRepository sagas;
    private final Clock clock;

    public StartRegistrationHandler(ElectionRepository elections, VoterRegistrationRepository registrations,
                                    SagaRepository sagas, Clock clock) {
        this.elections = elections;
        this.registrations = registrations;
        this.sagas = sagas;
        this.clock = clock;
    }

    @Transactional
    public Started execute(UUID electionId, Cui citizen) {
        elections.findById(electionId)
                .orElseThrow(() -> new NoSuchElementException("Election is not open for voter registration"))
                .requireOpenAt(clock.instant());
        if (registrations.find(electionId, citizen).isPresent()) {
            throw new IllegalStateException("Citizen is already registered for this election");
        }
        // Repetir la solicitud mientras hay una en curso devuelve esa misma ejecución.
        Optional<RegistrationSaga> active = sagas.findActive(electionId, citizen);
        if (active.isPresent()) {
            return new Started(active.get().id(), false);
        }
        // Las marcas de tiempo de la SAGA son técnicas y usan el reloj real, no el del calendario electoral.
        RegistrationSaga saga = RegistrationSaga.start(electionId, citizen, Instant.now());
        sagas.add(saga);
        return new Started(saga.id(), true);
    }

    /** @param isNew falso si ya había una ejecución en curso, que no debe lanzarse otra vez */
    public record Started(UUID sagaId, boolean isNew) {
    }
}
