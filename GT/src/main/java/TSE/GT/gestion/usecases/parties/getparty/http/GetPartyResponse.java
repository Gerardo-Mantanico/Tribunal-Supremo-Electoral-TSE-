package TSE.GT.gestion.usecases.parties.getparty.http;

import TSE.GT.gestion.domain.Party;
import TSE.GT.gestion.domain.PartyReview;
import TSE.GT.gestion.usecases.parties.getparty.core.GetPartyHandler.PartyDetail;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record GetPartyResponse(PartyData party, List<PartyReviewEntry> history) {
    public static GetPartyResponse from(PartyDetail detail) {
        return new GetPartyResponse(PartyData.from(detail.party()),
                detail.history().stream().map(PartyReviewEntry::from).toList());
    }

    public record PartyData(
            UUID id, UUID electionId, String name, String acronym, String phone, UUID logoFileId,
            UUID documentFileId, String representativeCui, Party.PartyStatus status, long version,
            Instant createdAt
    ) {
        static PartyData from(Party party) {
            return new PartyData(
                    party.id(), party.electionId(), party.name(), party.acronym(), party.phone(),
                    party.logoFileId(), party.documentFileId(), party.representativeCui(), party.status(),
                    party.version(), party.createdAt());
        }
    }

    public record PartyReviewEntry(
            UUID id, UUID partyId, Party.PartyStatus fromStatus, Party.PartyStatus toStatus,
            String reason, String actor, Instant at
    ) {
        static PartyReviewEntry from(PartyReview review) {
            return new PartyReviewEntry(
                    review.id(), review.partyId(), review.fromStatus(), review.toStatus(), review.reason(),
                    review.actor(), review.at());
        }
    }
}
