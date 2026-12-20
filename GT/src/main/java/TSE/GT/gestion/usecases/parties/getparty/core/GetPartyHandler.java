package TSE.GT.gestion.usecases.parties.getparty.core;

import TSE.GT.gestion.domain.Party;
import TSE.GT.gestion.domain.PartyRepository;
import TSE.GT.gestion.domain.PartyReview;
import TSE.GT.gestion.domain.PartyReviewRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class GetPartyHandler {
    private final PartyRepository parties;
    private final PartyReviewRepository reviews;

    public GetPartyHandler(PartyRepository parties, PartyReviewRepository reviews) {
        this.parties = parties;
        this.reviews = reviews;
    }

    public PartyDetail execute(UUID partyId) {
        Party party = parties.findById(partyId)
                .orElseThrow(() -> new IllegalArgumentException("Party was not found"));
        return new PartyDetail(party, reviews.findByPartyId(partyId));
    }

    public record PartyDetail(Party party, List<PartyReview> history) {
    }
}
