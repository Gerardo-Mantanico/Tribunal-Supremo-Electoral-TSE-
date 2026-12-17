package TSE.GT.candidacies.api;

import java.util.UUID;
import java.util.List;
import TSE.GT.candidacies.domain.Candidacy;

public interface CandidacyQueryApi {
    boolean existsApprovedForMunicipality(UUID electionId, String municipalityCode);
    List<Candidacy> approvedForElection(UUID electionId);
}
