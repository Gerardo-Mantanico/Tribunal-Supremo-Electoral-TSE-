package TSE.GT.gestion.domain;

import java.util.UUID;

public record VotingTable(UUID id, UUID centerId, String code, int capacity) {
    public VotingTable {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Table capacity must be positive");
        }
    }
}
