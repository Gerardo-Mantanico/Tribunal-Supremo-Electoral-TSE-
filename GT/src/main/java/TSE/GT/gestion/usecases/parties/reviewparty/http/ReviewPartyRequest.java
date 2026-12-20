package TSE.GT.gestion.usecases.parties.reviewparty.http;

import TSE.GT.gestion.domain.Party;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewPartyRequest(
        @NotNull Party.PartyStatus status,
        @Size(max = 500) String reason
) { }
