package TSE.GT.gestion.usecases.candidacies.getcandidacy.core;

import TSE.GT.gestion.domain.Candidacy;
import TSE.GT.gestion.domain.CandidacyRepository;
import TSE.GT.gestion.domain.CandidacyReview;
import TSE.GT.gestion.domain.CandidacyReviewRepository;
import TSE.GT.gestion.core.moduleapi.PartyQueryApi;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class GetCandidacyHandler {
    private final CandidacyRepository candidacies;
    private final CandidacyReviewRepository reviews;
    private final PartyQueryApi parties;

    public GetCandidacyHandler(CandidacyRepository candidacies, CandidacyReviewRepository reviews, PartyQueryApi parties) {
        this.candidacies = candidacies;
        this.reviews = reviews;
        this.parties = parties;
    }

    /** {@code representativeCui} es null para revisores y administrador; si no, solo ve las de su partido. */
    public CandidacyDetail execute(UUID candidacyId, String representativeCui) {
        Candidacy candidacy = candidacies.findById(candidacyId)
                .orElseThrow(() -> new NoSuchElementException("Candidacy was not found"));
        if (representativeCui != null && !parties.isRepresentative(candidacy.partyId(), representativeCui)) {
            throw new AccessDeniedException("Only the party representative can view this request");
        }
        return new CandidacyDetail(candidacy, reviews.findByCandidacyId(candidacyId));
    }

    public record CandidacyDetail(Candidacy candidacy, List<CandidacyReview> history) {
    }
}
