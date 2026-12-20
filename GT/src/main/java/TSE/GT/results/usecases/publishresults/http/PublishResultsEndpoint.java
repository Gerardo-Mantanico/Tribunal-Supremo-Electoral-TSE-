package TSE.GT.results.usecases.publishresults.http;

import TSE.GT.results.domain.ElectionResult;
import TSE.GT.results.usecases.publishresults.core.PublishResultsHandler;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}/results")
public class PublishResultsEndpoint {
    private final PublishResultsHandler handler;
    public PublishResultsEndpoint(PublishResultsHandler handler) { this.handler=handler; }

    @PostMapping("/preliminary/publish")
    @PreAuthorize("hasRole('ADMIN')")
    public ElectionResult preliminary(@PathVariable UUID electionId) { return handler.preliminary(electionId); }

    @PostMapping("/final/publish")
    @PreAuthorize("hasRole('ADMIN')")
    public ElectionResult finalResults(@PathVariable UUID electionId) { return handler.finalResults(electionId); }
}
