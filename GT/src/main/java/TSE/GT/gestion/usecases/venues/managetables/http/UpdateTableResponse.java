package TSE.GT.gestion.usecases.venues.managetables.http;

import TSE.GT.gestion.domain.VotingTable;

import java.util.UUID;

public record UpdateTableResponse(
        UUID id, UUID centerId, String code, int capacity
) {
    public static UpdateTableResponse from(VotingTable table) {
        return new UpdateTableResponse(
                table.id(), table.centerId(), table.code(), table.capacity());
    }
}
