package TSE.GT.gestion.core.moduleapi;

import java.util.UUID;

public interface PartyQueryApi {
    PartySummary requireById(UUID partyId);

    boolean isRepresentative(UUID partyId, String cui);

    boolean isApprovedLogo(UUID fileId);
}
