package TSE.GT.gestion.usecases.parties.registerparty.http;

import TSE.GT.gestion.domain.Party;

import java.time.Instant;
import java.util.UUID;

public record RegisterPartyResponse(
        UUID id, UUID electionId, String name, String acronym, String phone, UUID logoFileId,
        UUID documentFileId, String representativeCui, Party.PartyStatus status, long version,
        Instant createdAt
) {
    public static RegisterPartyResponse from(Party party) {
        return new RegisterPartyResponse(
                party.id(), party.electionId(), party.name(), party.acronym(), party.phone(),
                party.logoFileId(), party.documentFileId(), party.representativeCui(), party.status(),
                party.version(), party.createdAt());
    }
}
