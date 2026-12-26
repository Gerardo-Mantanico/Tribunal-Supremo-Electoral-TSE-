package TSE.votacion.voting.usecases.castvote.core;

import TSE.votacion.replica.core.moduleapi.Position;

import java.util.List;
import java.util.UUID;

public record CastVoteCommand(List<Selection> selections) {
    public CastVoteCommand {
        selections = List.copyOf(selections);
    }

    public record Selection(Position position, UUID candidacyId, boolean blank) {
    }
}
