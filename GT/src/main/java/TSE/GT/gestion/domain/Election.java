package TSE.GT.gestion.domain;

import TSE.GT.gestion.core.moduleapi.ElectionState;

import java.time.Instant;
import java.util.UUID;

public record Election(
        UUID id,
        String code,
        String name,
        Instant partyDeadline,
        Instant candidacyDeadline,
        Instant registrationDeadline,
        Instant votingStart,
        Instant votingEnd,
        ElectionState state,
        long version
) {
    public Election {
        if (partyDeadline == null || candidacyDeadline == null || registrationDeadline == null
                || votingStart == null || votingEnd == null) {
            throw new IllegalArgumentException("Election deadlines are required");
        }
        if (!(partyDeadline.isBefore(candidacyDeadline)
                && candidacyDeadline.isBefore(registrationDeadline)
                && !registrationDeadline.isAfter(votingStart)
                && votingStart.isBefore(votingEnd))) {
            throw new IllegalArgumentException("Election deadlines are out of order");
        }
    }

    public Election updateDates(Instant partyDeadline, Instant candidacyDeadline,
                                Instant registrationDeadline, Instant votingStart, Instant votingEnd) {
        requireState(ElectionState.CONFIGURACION,
                "Election dates can only be modified while in CONFIGURACION");
        return new Election(id, code, name, partyDeadline, candidacyDeadline, registrationDeadline,
                votingStart, votingEnd, state, version);
    }

    public Election schedule(Instant now) {
        requireState(ElectionState.CONFIGURACION, "Only an election in CONFIGURACION can be scheduled");
        if (now.isBefore(candidacyDeadline)) {
            throw new IllegalStateException("The candidacy registration deadline has not passed yet");
        }
        return withState(ElectionState.PROGRAMADA);
    }

    public Election open(Instant now) {
        requireState(ElectionState.PROGRAMADA, "Only a scheduled election can be opened");
        if (now.isBefore(votingStart)) {
            throw new IllegalStateException("The election cannot be opened before its voting start time");
        }
        return withState(ElectionState.ABIERTA);
    }

    public Election close(Instant now) {
        requireState(ElectionState.ABIERTA, "Only an open election can be closed");
        if (now.isBefore(votingEnd)) {
            throw new IllegalStateException("The election cannot be closed before its voting end time");
        }
        return withState(ElectionState.CERRADA);
    }

    public Election publish() {
        requireState(ElectionState.CERRADA, "Only a closed election can be published");
        return withState(ElectionState.PUBLICADA);
    }

    private Election withState(ElectionState nextState) {
        return new Election(id, code, name, partyDeadline, candidacyDeadline, registrationDeadline,
                votingStart, votingEnd, nextState, version);
    }

    private void requireState(ElectionState expected, String message) {
        if (state != expected) {
            throw new IllegalStateException(message);
        }
    }
}
