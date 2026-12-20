package TSE.GT.gestion.usecases.parties.registerparty.core;

import java.util.UUID;

public record RegisterPartyCommand(
        String name,
        String acronym,
        String phone,
        UUID logoFileId,
        UUID documentFileId
) {
}
