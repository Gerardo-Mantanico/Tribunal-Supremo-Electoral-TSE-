package TSE.GT.gestion.usecases.venues.managetables.http;

import TSE.GT.gestion.domain.VotingTable;

import java.util.UUID;

public record CreateTableResponse(
        UUID id, UUID centerId, String code, int capacity
) {
    public static CreateTableResponse from(VotingTable table) {
        return new CreateTableResponse(
                table.id(), table.centerId(), table.code(), table.capacity());
    }
}
