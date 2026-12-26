package TSE.votacion.voting.domain;

import TSE.votacion.replica.core.moduleapi.Position;

import java.util.Objects;
import java.util.UUID;

/** Marca del elector para un cargo: una candidatura o voto en blanco, nunca ambos ni ninguno. */
public record Selection(Position position, UUID candidacyId, boolean blank) {
    public Selection {
        Objects.requireNonNull(position, "position");
        if (blank != (candidacyId == null)) {
            throw new IllegalArgumentException("A selection is either a candidacy or a blank vote");
        }
    }
}
