package TSE.GT.gestion.usecases.candidacies.listcandidacies.core;

import TSE.GT.gestion.core.moduleapi.PartyQueryApi;
import TSE.GT.gestion.domain.Candidacy;
import TSE.GT.gestion.domain.CandidacyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** §11: candidaturas filtradas por estado, cargo y municipio. El representante solo ve las de su partido. */
@Service
public class ListCandidaciesHandler {
    private final CandidacyRepository candidacies;
    private final PartyQueryApi parties;

    public ListCandidaciesHandler(CandidacyRepository candidacies, PartyQueryApi parties) {
        this.candidacies = candidacies;
        this.parties = parties;
    }

    @Transactional(readOnly = true)
    public List<Candidacy> execute(ListCandidaciesQuery query) {
        List<Candidacy> all = candidacies.findByElection(query.electionId(), query.status(),
                query.position(), query.municipalityCode());
        if (query.representativeCui() == null) {
            return all;
        }
        return all.stream()
                .filter(c -> parties.isRepresentative(c.partyId(), query.representativeCui()))
                .toList();
    }
}
