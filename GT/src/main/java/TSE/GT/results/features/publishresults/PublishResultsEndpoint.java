package TSE.GT.results.features.publishresults;

import TSE.GT.results.domain.ElectionResult;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}/results")
public class PublishResultsEndpoint {
    private final PublishResultsHandler handler;
    public PublishResultsEndpoint(PublishResultsHandler handler) { this.handler=handler; }
    @PostMapping("/preliminary/publish") public ElectionResult preliminary(@PathVariable UUID electionId) { return handler.preliminary(electionId); }
    @PostMapping("/final/publish") public ElectionResult finalResults(@PathVariable UUID electionId) { return handler.finalResults(electionId); }
}
