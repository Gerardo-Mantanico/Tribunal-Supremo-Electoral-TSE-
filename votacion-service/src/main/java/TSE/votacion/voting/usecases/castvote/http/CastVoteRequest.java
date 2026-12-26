package TSE.votacion.voting.usecases.castvote.http;

import TSE.votacion.replica.core.moduleapi.Position;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record CastVoteRequest(
        @NotEmpty List<@Valid VoteSelectionRequest> selections
) {
    public record VoteSelectionRequest(@NotNull Position position, UUID candidacyId, boolean blank) { }
}
