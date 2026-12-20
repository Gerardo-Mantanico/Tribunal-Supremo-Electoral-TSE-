package TSE.GT.gestion.usecases.parties.reviewparty.core;

import TSE.GT.gestion.domain.Party;

public record ReviewPartyCommand(Party.PartyStatus status, String reason) {
}
