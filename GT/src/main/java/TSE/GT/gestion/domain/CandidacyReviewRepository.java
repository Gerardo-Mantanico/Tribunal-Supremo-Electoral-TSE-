package TSE.GT.gestion.domain;

import java.util.List;
import java.util.UUID;

public interface CandidacyReviewRepository {
    CandidacyReview save(CandidacyReview review);
    List<CandidacyReview> findByCandidacyId(UUID candidacyId);
}
