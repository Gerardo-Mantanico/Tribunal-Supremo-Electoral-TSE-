package TSE.empadronamiento.infrastructure.saga;

import TSE.empadronamiento.core.port.out.SagaRepository;
import TSE.empadronamiento.platform.shared.trace.TraceContext;
import TSE.empadronamiento.usecases.registervoter.core.RegistrationSagaOrchestrator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Cierra las SAGAS que quedaron a medias por una caída o porque el monolito no pudo liberar el lugar. El tiempo de
 * espera debe superar la duración máxima de una ejecución normal.
 */
@Component
public class SagaRecovery {
    private static final Logger log = LoggerFactory.getLogger(SagaRecovery.class);
    private static final int BATCH = 20;

    private final SagaRepository sagas;
    private final RegistrationSagaOrchestrator orchestrator;
    private final Duration stalledAfter;

    public SagaRecovery(SagaRepository sagas, RegistrationSagaOrchestrator orchestrator,
                        @Value("${saga.recovery.stalled-after:30s}") Duration stalledAfter) {
        this.sagas = sagas;
        this.orchestrator = orchestrator;
        this.stalledAfter = stalledAfter;
    }

    @Scheduled(fixedDelayString = "${saga.recovery.interval-ms:5000}")
    public void recoverStalled() {
        for (UUID sagaId : sagas.findStalled(Instant.now().minus(stalledAfter), BATCH)) {
            try {
                TraceContext.runWith(null, () -> orchestrator.recover(sagaId));
            } catch (RuntimeException ex) {
                log.error("Registration saga {} could not be recovered", sagaId, ex);
            }
        }
    }
}
