package TSE.empadronamiento.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Ejecución del empadronamiento de un ciudadano. Decide qué transiciones son válidas y anota cada paso; el
 * orquestador solo ejecuta lo que ella permite. Su identificador es también el de la reserva en el monolito.
 */
public final class RegistrationSaga {
    private final UUID id;
    private final UUID electionId;
    private final Cui citizen;
    private final Instant startedAt;
    private final List<SagaStep> steps;
    private final long version;
    private SagaState state;
    private String email;
    private MunicipalityCode municipality;
    private Seat seat;
    private SagaFailure failure;
    private Instant updatedAt;

    private RegistrationSaga(Snapshot snapshot) {
        id = snapshot.id();
        electionId = snapshot.electionId();
        citizen = snapshot.citizen();
        state = snapshot.state();
        email = snapshot.email();
        municipality = snapshot.municipality();
        seat = snapshot.seat();
        failure = snapshot.failure();
        steps = new ArrayList<>(snapshot.steps());
        startedAt = snapshot.startedAt();
        updatedAt = snapshot.updatedAt();
        version = snapshot.version();
    }

    /** Paso 1: la solicitud ya fue validada contra la copia local de la elección y el padrón. */
    public static RegistrationSaga start(UUID electionId, Cui citizen, Instant now) {
        RegistrationSaga saga = new RegistrationSaga(new Snapshot(UUID.randomUUID(), electionId, citizen,
                SagaState.INICIADA, null, null, null, null, List.of(), now, now, 0));
        saga.record(SagaStep.Name.VALIDAR_SOLICITUD, SagaStep.Outcome.COMPLETADO, null, now);
        return saga;
    }

    public static RegistrationSaga restore(Snapshot snapshot) {
        return new RegistrationSaga(snapshot);
    }

    /** Paso 2 aprobado. Desde aquí puede existir una reserva en el monolito, aunque no haya respuesta. */
    public void citizenValidated(MunicipalityCode municipality, String email, Instant now) {
        requireState(SagaState.INICIADA);
        this.municipality = municipality;
        this.email = email;
        state = SagaState.RESERVANDO;
        record(SagaStep.Name.VALIDAR_CIUDADANO, SagaStep.Outcome.COMPLETADO, null, now);
    }

    /** Paso 3 aprobado. */
    public void seatReserved(Seat seat, Instant now) {
        requireState(SagaState.RESERVANDO);
        this.seat = seat;
        state = SagaState.LUGAR_RESERVADO;
        record(SagaStep.Name.RESERVAR_LUGAR, SagaStep.Outcome.COMPLETADO,
                "Centro " + seat.centerCode() + ", mesa " + seat.tableCode(), now);
    }

    /** Pasos 4 y 5: padrón, confirmación y evento se guardan en la misma transacción. */
    public void completed(Instant now) {
        requireState(SagaState.LUGAR_RESERVADO);
        state = SagaState.COMPLETADA;
        record(SagaStep.Name.REGISTRAR_PADRON, SagaStep.Outcome.COMPLETADO, null, now);
        record(SagaStep.Name.CONFIRMAR, SagaStep.Outcome.COMPLETADO, null, now);
    }

    /** Termina sin compensar: se sabe con certeza que no hay lugar reservado. */
    public void rejected(SagaFailure failure, Instant now) {
        SagaStep.Name step = switch (state) {
            case INICIADA -> SagaStep.Name.VALIDAR_CIUDADANO;
            case RESERVANDO -> SagaStep.Name.RESERVAR_LUGAR;
            default -> throw invalidTransition();
        };
        this.failure = failure;
        state = SagaState.FALLIDA;
        record(step, SagaStep.Outcome.FALLIDO, failure.reason(), now);
    }

    /** Hay, o podría haber, un lugar reservado: debe liberarse antes de terminar. */
    public void compensationRequired(SagaFailure failure, Instant now) {
        SagaStep.Name step = switch (state) {
            case RESERVANDO -> SagaStep.Name.RESERVAR_LUGAR;
            case LUGAR_RESERVADO -> SagaStep.Name.REGISTRAR_PADRON;
            default -> throw invalidTransition();
        };
        this.failure = failure;
        state = SagaState.COMPENSANDO;
        record(step, SagaStep.Outcome.FALLIDO, failure.reason(), now);
    }

    /** El monolito no confirmó la liberación; se reintentará sin límite, porque el lugar no puede quedar tomado. */
    public void releasePending(String cause, Instant now) {
        requireState(SagaState.COMPENSANDO);
        record(SagaStep.Name.LIBERAR_LUGAR, SagaStep.Outcome.PENDIENTE, cause, now);
    }

    public void compensated(Instant now) {
        requireState(SagaState.COMPENSANDO);
        state = SagaState.COMPENSADA;
        record(SagaStep.Name.LIBERAR_LUGAR, SagaStep.Outcome.COMPLETADO, null, now);
    }

    public Seat requireSeat() {
        if (seat == null) {
            throw new IllegalStateException("The saga has no reserved seat");
        }
        return seat;
    }

    /** El ciudadano ya puede conocer su resultado, aunque la liberación del lugar siga reintentándose. */
    public boolean hasOutcome() {
        return state.isFinal() || steps.getLast().outcome() == SagaStep.Outcome.PENDIENTE;
    }

    public boolean belongsTo(Cui cui) {
        return citizen.equals(cui);
    }

    private void record(SagaStep.Name name, SagaStep.Outcome outcome, String detail, Instant now) {
        SagaStep step = new SagaStep(name, outcome, detail, now);
        // Los reintentos de liberación actualizan su única anotación en vez de alargar el historial.
        if (!steps.isEmpty() && steps.getLast().name() == name
                && steps.getLast().outcome() == SagaStep.Outcome.PENDIENTE) {
            steps.removeLast();
        }
        steps.add(step);
        updatedAt = now;
    }

    private void requireState(SagaState expected) {
        if (state != expected) {
            throw invalidTransition();
        }
    }

    private IllegalStateException invalidTransition() {
        return new IllegalStateException("The registration saga does not allow that step while " + state);
    }

    public UUID id() {
        return id;
    }

    public UUID electionId() {
        return electionId;
    }

    public Cui citizen() {
        return citizen;
    }

    public SagaState state() {
        return state;
    }

    public MunicipalityCode municipality() {
        return municipality;
    }

    public String email() {
        return email;
    }

    public Optional<Seat> seat() {
        return Optional.ofNullable(seat);
    }

    public Optional<SagaFailure> failure() {
        return Optional.ofNullable(failure);
    }

    public Snapshot snapshot() {
        return new Snapshot(id, electionId, citizen, state, email, municipality, seat, failure, steps, startedAt,
                updatedAt, version);
    }

    /** Estado completo para guardar y restaurar el agregado. */
    public record Snapshot(UUID id, UUID electionId, Cui citizen, SagaState state, String email,
                           MunicipalityCode municipality, Seat seat, SagaFailure failure, List<SagaStep> steps,
                           Instant startedAt, Instant updatedAt, long version) {
        public Snapshot {
            steps = List.copyOf(steps);
        }
    }
}
