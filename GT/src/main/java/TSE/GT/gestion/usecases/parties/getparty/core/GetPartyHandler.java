package TSE.GT.gestion.usecases.parties.getparty.core;

import TSE.GT.gestion.domain.Party;
import TSE.GT.gestion.domain.PartyRepository;
import TSE.GT.gestion.domain.PartyReview;
import TSE.GT.gestion.domain.PartyReviewRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class GetPartyHandler {
    private final PartyRepository parties;
    private final PartyReviewRepository reviews;

    public GetPartyHandler(PartyRepository parties, PartyReviewRepository reviews) {
        this.parties = parties;
        this.reviews = reviews;
    }

    /** {@code representativeCui} es null para revisores y administrador; si no, solo ve su propio partido. */
    public PartyDetail execute(UUID partyId, String representativeCui) {
        Party party = parties.findById(partyId)
                .orElseThrow(() -> new NoSuchElementException("Party was not found"));
        if (representativeCui != null && !party.representativeCui().equals(representativeCui)) {
            throw new AccessDeniedException("Only the party representative can view this request");
        }
        return new PartyDetail(party, reviews.findByPartyId(partyId));
    }

    public record PartyDetail(Party party, List<PartyReview> history) {
    }
}
