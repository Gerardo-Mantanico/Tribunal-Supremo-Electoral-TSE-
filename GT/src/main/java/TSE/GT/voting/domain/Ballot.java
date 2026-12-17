package TSE.GT.voting.domain;

import java.util.List;
import java.util.UUID;

public record Ballot(UUID id, UUID electionId, String municipalityCode, List<Selection> selections) {
    public Ballot {
        if (selections == null || selections.isEmpty()) {
            throw new IllegalArgumentException("A ballot requires selections");
        }
        selections = List.copyOf(selections);
    }
}
