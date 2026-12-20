package TSE.GT.gestion.usecases.candidacies.listcandidacies.core;

import TSE.GT.gestion.domain.Candidacy;
import TSE.GT.gestion.domain.CandidacyRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ListCandidaciesHandler {
    private final CandidacyRepository candidacies;

    public ListCandidaciesHandler(CandidacyRepository candidacies) {
        this.candidacies = candidacies;
    }

    public List<Candidacy> execute(ListCandidaciesQuery query) {
        return candidacies.findByElection(query.electionId(), query.status(),
                query.position(), query.municipalityCode());
    }
}
