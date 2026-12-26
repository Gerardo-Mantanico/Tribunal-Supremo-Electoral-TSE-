package TSE.empadronamiento.usecases.registervoter.core;

import TSE.empadronamiento.core.event.RegistrationConfirmed;
import TSE.empadronamiento.core.port.out.ElectionRepository;
import TSE.empadronamiento.core.port.out.RegistrationFault;
import TSE.empadronamiento.core.port.out.SagaRepository;
import TSE.empadronamiento.core.port.out.VoterRegistrationRepository;
import TSE.empadronamiento.domain.RegistrationElection;
import TSE.empadronamiento.domain.RegistrationSaga;
import TSE.empadronamiento.domain.VoterRegistration;
import TSE.empadronamiento.platform.messaging.EventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/** Pasos 4 y 5: padrón, SAGA completada y evento se confirman juntos o no se confirma ninguno. */
@Service
public class CompleteRegistrationHandler {
    private final ElectionRepository elections;
    private final VoterRegistrationRepository registrations;
    private final SagaRepository sagas;
    private final EventPublisher events;
    private final Clock clock;
    private final List<RegistrationFault> faults;

    public CompleteRegistrationHandler(ElectionRepository elections, VoterRegistrationRepository registrations,
                                       SagaRepository sagas, EventPublisher events, Clock clock,
                                       List<RegistrationFault> faults) {
        this.elections = elections;
        this.registrations = registrations;
        this.sagas = sagas;
        this.events = events;
        this.clock = clock;
        this.faults = faults;
    }

    @Transactional
    public RegistrationSaga execute(RegistrationSaga saga) {
        faults.forEach(fault -> fault.beforeRegistering(saga.citizen()));
        RegistrationElection election = elections.findById(saga.electionId()).orElseThrow();
        VoterRegistration registration = VoterRegistration.from(saga, clock.instant());
        registrations.add(registration);
        saga.completed(Instant.now());
        RegistrationSaga saved = sagas.update(saga);
        events.publish(RegistrationConfirmed.TYPE, RegistrationConfirmed.of(registration, election, saga.email()));
        return saved;
    }
}
