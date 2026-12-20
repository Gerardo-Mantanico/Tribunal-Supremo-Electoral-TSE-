package TSE.GT.gestion.usecases.candidacies.listpubliccandidacies.http;

import TSE.GT.gestion.core.moduleapi.CandidacySummary;
import TSE.GT.gestion.usecases.candidacies.listpubliccandidacies.core.ListPublicCandidaciesHandler;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/public/elections/{electionId}/candidacies")
public class PublicCandidaciesEndpoint {
    private final ListPublicCandidaciesHandler handler;

    public PublicCandidaciesEndpoint(ListPublicCandidaciesHandler handler) {
        this.handler = handler;
    }

    @GetMapping
    public List<CandidacySummary> approved(@PathVariable UUID electionId) {
        return handler.execute(electionId);
    }
}
