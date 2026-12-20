package TSE.GT.voting.domain;

import TSE.GT.gestion.core.moduleapi.Position;

import java.util.UUID;

public record Selection(Position position, UUID candidacyId, boolean blank) {
    public Selection {
        if ((blank && candidacyId != null) || (!blank && candidacyId == null)) {
            throw new IllegalArgumentException("Blank selections cannot have a candidacy");
        }
    }
}
