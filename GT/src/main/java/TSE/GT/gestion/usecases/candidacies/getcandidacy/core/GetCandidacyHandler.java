package TSE.GT.gestion.usecases.candidacies.getcandidacy.core;

import TSE.GT.gestion.domain.Candidacy;
import TSE.GT.gestion.domain.CandidacyRepository;
import TSE.GT.gestion.domain.CandidacyReview;
import TSE.GT.gestion.domain.CandidacyReviewRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class GetCandidacyHandler {
    private final CandidacyRepository candidacies;
    private final CandidacyReviewRepository reviews;

    public GetCandidacyHandler(CandidacyRepository candidacies, CandidacyReviewRepository reviews) {
        this.candidacies = candidacies;
        this.reviews = reviews;
    }

    public CandidacyDetail execute(UUID candidacyId) {
        Candidacy candidacy = candidacies.findById(candidacyId)
                .orElseThrow(() -> new IllegalArgumentException("Candidacy was not found"));
        return new CandidacyDetail(candidacy, reviews.findByCandidacyId(candidacyId));
    }

    public record CandidacyDetail(Candidacy candidacy, List<CandidacyReview> history) {
    }
}
