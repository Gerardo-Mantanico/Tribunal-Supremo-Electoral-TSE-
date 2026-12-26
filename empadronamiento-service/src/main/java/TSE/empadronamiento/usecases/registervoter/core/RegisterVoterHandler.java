package TSE.empadronamiento.usecases.registervoter.core;

import TSE.empadronamiento.core.port.out.SagaRepository;
import TSE.empadronamiento.domain.Cui;
import TSE.empadronamiento.domain.RegistrationSaga;
import TSE.empadronamiento.platform.shared.trace.TraceContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ExecutorService;

/** Lanza la SAGA y espera su resultado hasta un máximo; si tarda más, sigue sola y se consulta después. */
@Service
public class RegisterVoterHandler {
    private static final long POLL_MS = 50;

    private final StartRegistrationHandler start;
    private final RegistrationSagaOrchestrator orchestrator;
    private final SagaRepository sagas;
    private final ExecutorService executor;
    private final Duration maxWait;

    public RegisterVoterHandler(StartRegistrationHandler start, RegistrationSagaOrchestrator orchestrator,
                                SagaRepository sagas, ExecutorService sagaExecutor,
                                @Value("${saga.max-wait:8s}") Duration maxWait) {
        this.start = start;
        this.orchestrator = orchestrator;
        this.sagas = sagas;
        this.executor = sagaExecutor;
        this.maxWait = maxWait;
    }

    public RegistrationSaga execute(UUID electionId, Cui citizen) {
        StartRegistrationHandler.Started started = start.execute(electionId, citizen);
        if (started.isNew()) {
            String traceId = TraceContext.currentOrNew();
            executor.execute(() -> TraceContext.runWith(traceId, () -> orchestrator.run(started.sagaId())));
        }
        return waitForResult(started.sagaId());
    }

    private RegistrationSaga waitForResult(UUID sagaId) {
        long limit = System.nanoTime() + maxWait.toNanos();
        RegistrationSaga saga = sagas.findById(sagaId).orElseThrow();
        while (!saga.hasOutcome() && System.nanoTime() < limit) {
            try {
                Thread.sleep(POLL_MS);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return saga;
            }
            saga = sagas.findById(sagaId).orElseThrow();
        }
        return saga;
    }
}
