package TSE.GT.gestion.usecases.parties.reviewparty.http;

import TSE.GT.gestion.domain.Party;

import java.time.Instant;
import java.util.UUID;

public record ReviewPartyResponse(
        UUID id, UUID electionId, String name, String acronym, String phone, UUID logoFileId,
        UUID documentFileId, String representativeCui, Party.PartyStatus status, long version,
        Instant createdAt
) {
    public static ReviewPartyResponse from(Party party) {
        return new ReviewPartyResponse(
                party.id(), party.electionId(), party.name(), party.acronym(), party.phone(),
                party.logoFileId(), party.documentFileId(), party.representativeCui(), party.status(),
                party.version(), party.createdAt());
    }
}
