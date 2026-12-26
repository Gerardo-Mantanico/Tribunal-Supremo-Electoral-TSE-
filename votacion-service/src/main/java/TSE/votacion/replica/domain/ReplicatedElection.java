package TSE.votacion.replica.domain;

import TSE.votacion.replica.core.moduleapi.ElectionState;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Elección tal como la ve votación. Los eventos pueden repetirse, así que volver a un paso ya dado no hace nada y
 * devuelve {@code false}; saltarse un paso es un error.
 */
public final class ReplicatedElection {
    private final UUID id;
    private final String code;
    private final String name;
    private final Instant registrationDeadline;
    private final Instant votingStart;
    private final Instant votingEnd;
    private ElectionState state;
    private Instant openedAt;
    private Instant closedAt;

    private ReplicatedElection(UUID id, String code, String name, Instant registrationDeadline, Instant votingStart,
                               Instant votingEnd, ElectionState state, Instant openedAt, Instant closedAt) {
        this.id = Objects.requireNonNull(id, "id");
        this.code = Objects.requireNonNull(code, "code");
        this.name = Objects.requireNonNull(name, "name");
        this.registrationDeadline = Objects.requireNonNull(registrationDeadline, "registrationDeadline");
        this.votingStart = Objects.requireNonNull(votingStart, "votingStart");
        this.votingEnd = Objects.requireNonNull(votingEnd, "votingEnd");
        if (!votingStart.isBefore(votingEnd)) {
            throw new IllegalArgumentException("Voting must start before it ends");
        }
        this.state = Objects.requireNonNull(state, "state");
        this.openedAt = openedAt;
        this.closedAt = closedAt;
    }

    public static ReplicatedElection scheduled(UUID id, String code, String name, Instant registrationDeadline,
                                               Instant votingStart, Instant votingEnd) {
        return new ReplicatedElection(id, code, name, registrationDeadline, votingStart, votingEnd,
                ElectionState.PROGRAMADA, null, null);
    }

    public static ReplicatedElection restore(UUID id, String code, String name, Instant registrationDeadline,
                                             Instant votingStart, Instant votingEnd, ElectionState state,
                                             Instant openedAt, Instant closedAt) {
        return new ReplicatedElection(id, code, name, registrationDeadline, votingStart, votingEnd, state,
                openedAt, closedAt);
    }

    public boolean open(Instant at) {
        if (state != ElectionState.PROGRAMADA) {
            return false;
        }
        state = ElectionState.ABIERTA;
        openedAt = Objects.requireNonNull(at, "openedAt");
        return true;
    }

    public boolean close(Instant at) {
        if (state == ElectionState.PROGRAMADA) {
            throw new IllegalStateException("Election " + code + " cannot be closed before it is opened");
        }
        if (state != ElectionState.ABIERTA) {
            return false;
        }
        state = ElectionState.CERRADA;
        closedAt = Objects.requireNonNull(at, "closedAt");
        return true;
    }

    public boolean publish() {
        if (state == ElectionState.PUBLICADA) {
            return false;
        }
        if (state != ElectionState.CERRADA) {
            throw new IllegalStateException("Election " + code + " cannot be published before it is closed");
        }
        state = ElectionState.PUBLICADA;
        return true;
    }

    public UUID id() {
        return id;
    }

    public String code() {
        return code;
    }

    public String name() {
        return name;
    }

    public Instant registrationDeadline() {
        return registrationDeadline;
    }

    public Instant votingStart() {
        return votingStart;
    }

    public Instant votingEnd() {
        return votingEnd;
    }

    public ElectionState state() {
        return state;
    }

    public Instant openedAt() {
        return openedAt;
    }

    public Instant closedAt() {
        return closedAt;
    }
}
