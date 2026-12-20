package TSE.GT.gestion.usecases.candidacies.listpubliccandidacies.core;

import TSE.GT.gestion.core.moduleapi.CandidacyQueryApi;
import TSE.GT.gestion.core.moduleapi.CandidacySummary;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class ListPublicCandidaciesHandler {
    private final CandidacyQueryApi candidacies;

    public ListPublicCandidaciesHandler(CandidacyQueryApi candidacies) {
        this.candidacies = candidacies;
    }

    public List<CandidacySummary> execute(UUID electionId) {
        return candidacies.approvedForElection(electionId);
    }
}
