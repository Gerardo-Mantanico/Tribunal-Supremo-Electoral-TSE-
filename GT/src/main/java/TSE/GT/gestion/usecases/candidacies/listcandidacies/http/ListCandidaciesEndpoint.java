package TSE.GT.gestion.usecases.candidacies.listcandidacies.http;

import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.gestion.domain.Candidacy;
import TSE.GT.gestion.usecases.candidacies.listcandidacies.core.ListCandidaciesHandler;
import TSE.GT.gestion.usecases.candidacies.listcandidacies.core.ListCandidaciesQuery;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/candidacies")
public class ListCandidaciesEndpoint {
    private final ListCandidaciesHandler handler;
    public ListCandidaciesEndpoint(ListCandidaciesHandler handler) { this.handler=handler; }

    @GetMapping
    public List<Candidacy> list(@RequestParam UUID electionId,
                                @RequestParam(required=false) Candidacy.Status status,
                                @RequestParam(required=false) Position position,
                                @RequestParam(required=false) String municipality) {
        return handler.execute(new ListCandidaciesQuery(electionId, status, position, municipality));
    }
}
