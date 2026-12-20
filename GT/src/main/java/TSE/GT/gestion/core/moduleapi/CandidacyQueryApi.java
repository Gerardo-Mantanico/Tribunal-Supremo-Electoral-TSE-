package TSE.GT.gestion.core.moduleapi;

import java.util.UUID;
import java.util.List;

public interface CandidacyQueryApi {
    boolean existsApprovedForMunicipality(UUID electionId, String municipalityCode);
    List<CandidacySummary> approvedForElection(UUID electionId);

    boolean isApprovedPhoto(UUID fileId);
}
