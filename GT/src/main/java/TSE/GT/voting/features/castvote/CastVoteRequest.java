package TSE.GT.voting.features.castvote;

import TSE.GT.candidacies.domain.Position;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record CastVoteRequest(
        @NotBlank String cui,
        @NotEmpty List<@Valid VoteSelectionRequest> selections
) {
    public record VoteSelectionRequest(@NotNull Position position, UUID candidacyId, boolean blank) { }
}
