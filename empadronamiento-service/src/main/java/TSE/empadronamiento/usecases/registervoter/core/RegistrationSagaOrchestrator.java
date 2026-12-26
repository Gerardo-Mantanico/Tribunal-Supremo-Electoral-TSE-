package TSE.empadronamiento.usecases.registervoter.core;

import TSE.empadronamiento.core.port.out.CitizenDirectory;
import TSE.empadronamiento.core.port.out.ElectionRepository;
import TSE.empadronamiento.core.port.out.SagaRepository;
import TSE.empadronamiento.core.port.out.SeatReservations;
import TSE.empadronamiento.domain.EligibilityPolicy;
import TSE.empadronamiento.domain.MunicipalityCode;
import TSE.empadronamiento.domain.RegistrationSaga;
import TSE.empadronamiento.domain.SagaFailure;
import TSE.empadronamiento.domain.SagaState;
import TSE.empadronamiento.platform.client.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

/**
 * Orquestador de la SAGA. Guarda el estado antes de cada llamada externa, de modo que una caída en cualquier punto
 * deja claro si puede haber un lugar reservado; {@link #recover} termina lo que haya quedado a medias.
 */
@Service
public class RegistrationSagaOrchestrator {
    private static final Logger log = LoggerFactory.getLogger(RegistrationSagaOrchestrator.class);

    private final SagaRepository sagas;
    private final ElectionRepository elections;
    private final CitizenDirectory citizens;
    private final SeatReservations seats;
    private final EligibilityPolicy eligibility;
    private final CompleteRegistrationHandler completion;

    public RegistrationSagaOrchestrator(SagaRepository sagas, ElectionRepository elections, CitizenDirectory citizens,
                                        SeatReservations seats, EligibilityPolicy eligibility,
                                        CompleteRegistrationHandler completion) {
        this.sagas = sagas;
        this.elections = elections;
        this.citizens = citizens;
        this.seats = seats;
        this.eligibility = eligibility;
        this.completion = completion;
    }

    public void run(UUID sagaId) {
        RegistrationSaga saga = sagas.findById(sagaId).orElseThrow();
        try {
            saga = validateCitizen(saga);
            if (saga.state() == SagaState.RESERVANDO) {
                saga = reserveSeat(saga);
            }
            if (saga.state() == SagaState.LUGAR_RESERVADO) {
                saga = register(saga);
            }
            if (saga.state() == SagaState.COMPENSANDO) {
                saga = releaseSeat(saga);
            }
            log.info("Registration saga {} ended its run as {}", sagaId, saga.state());
        } catch (OptimisticLockingFailureException takenOver) {
            log.warn("Registration saga {} was taken over by the recovery process", sagaId);
        }
    }

    /** Termina una SAGA abandonada: nunca avanza hacia adelante, solo cierra o compensa. */
    public void recover(UUID sagaId) {
        RegistrationSaga saga = sagas.findById(sagaId).orElseThrow();
        SagaFailure interrupted = new SagaFailure(SagaFailure.Code.INTERRUMPIDA,
                "La ejecución se interrumpió antes de terminar");
        try {
            switch (saga.state()) {
                case INICIADA -> {
                    saga.rejected(interrupted, Instant.now());
                    sagas.update(saga);
                }
                case RESERVANDO, LUGAR_RESERVADO -> releaseSeat(compensate(saga, interrupted));
                case COMPENSANDO -> releaseSeat(saga);
                default -> { }
            }
        } catch (OptimisticLockingFailureException stillRunning) {
            log.info("Registration saga {} advanced on its own", sagaId);
        }
    }

    /** Paso 2. */
    private RegistrationSaga validateCitizen(RegistrationSaga saga) {
        try {
            CitizenDirectory.Citizen citizen = citizens.find(saga.citizen())
                    .orElseThrow(() -> new IllegalArgumentException("Citizen was not found in RENAP"));
            eligibility.check(citizen.birthDate(), citizen.enabled(),
                    elections.findById(saga.electionId()).orElseThrow().votingDay());
            // La mesa se asigna por el municipio de residencia que certifica RENAP, no por un dato del cliente.
            saga.citizenValidated(new MunicipalityCode(citizen.municipalityCode()), citizen.email(), Instant.now());
        } catch (IllegalArgumentException notEligible) {
            saga.rejected(new SagaFailure(SagaFailure.Code.NO_ELEGIBLE, notEligible.getMessage()), Instant.now());
        } catch (ServiceUnavailableException unavailable) {
            saga.rejected(unavailable(unavailable), Instant.now());
        }
        return sagas.update(saga);
    }

    /** Paso 3. Sin respuesta segura del monolito, el lugar podría estar tomado: se compensa siempre. */
    private RegistrationSaga reserveSeat(RegistrationSaga saga) {
        try {
            saga.seatReserved(seats.reserve(saga.id(), saga.electionId(), saga.municipality()), Instant.now());
        } catch (SeatReservations.RejectedException noSeat) {
            SagaFailure failure = new SagaFailure(SagaFailure.Code.SIN_CUPO, noSeat.getMessage());
            if (noSeat.seatMayBeTaken()) {
                return compensate(saga, failure);
            }
            saga.rejected(failure, Instant.now());
        } catch (ServiceUnavailableException uncertain) {
            return compensate(saga, unavailable(uncertain));
        }
        return sagas.update(saga);
    }

    /** Pasos 4 y 5. */
    private RegistrationSaga register(RegistrationSaga saga) {
        try {
            return completion.execute(saga);
        } catch (OptimisticLockingFailureException takenOver) {
            throw takenOver;
        } catch (DataIntegrityViolationException duplicate) {
            return compensate(reload(saga), new SagaFailure(SagaFailure.Code.CONFLICTO,
                    "Citizen is already registered for this election"));
        } catch (RuntimeException failed) {
            log.error("Registration saga {} could not write the electoral roll", saga.id(), failed);
            return compensate(reload(saga), new SagaFailure(SagaFailure.Code.REGISTRO_FALLIDO,
                    "No se pudo registrar al ciudadano en el padrón"));
        }
    }

    /** La transacción fallida dejó el objeto en memoria adelantado respecto a lo guardado. */
    private RegistrationSaga reload(RegistrationSaga saga) {
        return sagas.findById(saga.id()).orElseThrow();
    }

    private RegistrationSaga compensate(RegistrationSaga saga, SagaFailure failure) {
        saga.compensationRequired(failure, Instant.now());
        return sagas.update(saga);
    }

    private RegistrationSaga releaseSeat(RegistrationSaga saga) {
        try {
            seats.release(saga.id());
            saga.compensated(Instant.now());
        } catch (RuntimeException pending) {
            log.warn("Seat of saga {} is not released yet, will retry: {}", saga.id(), pending.getMessage());
            saga.releasePending("Liberación pendiente, se reintentará: " + pending.getMessage(), Instant.now());
        }
        return sagas.update(saga);
    }

    private static SagaFailure unavailable(ServiceUnavailableException failure) {
        return new SagaFailure(failure.isTimeout() ? SagaFailure.Code.TIEMPO_AGOTADO
                : SagaFailure.Code.SERVICIO_NO_DISPONIBLE, failure.getMessage());
    }
}
