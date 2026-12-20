package TSE.GT.gestion.domain;

import java.util.List;
import java.util.UUID;

public interface PartyReviewRepository {
    PartyReview save(PartyReview review);
    List<PartyReview> findByPartyId(UUID partyId);
}
