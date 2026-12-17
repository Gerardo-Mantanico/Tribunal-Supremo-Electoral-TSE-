package TSE.GT.parties.api;

import TSE.GT.parties.domain.Party;

import java.util.UUID;

public interface PartyQueryApi {
    Party requireById(UUID partyId);

    boolean isRepresentative(UUID partyId, String cui);
}
