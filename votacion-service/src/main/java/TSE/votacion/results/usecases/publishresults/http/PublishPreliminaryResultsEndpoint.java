package TSE.votacion.results.usecases.publishresults.http;

import TSE.votacion.results.usecases.publishresults.core.PublishResultsHandler;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}/results/preliminary/publish")
public class PublishPreliminaryResultsEndpoint {
    private final PublishResultsHandler handler;

    public PublishPreliminaryResultsEndpoint(PublishResultsHandler handler) {
        this.handler = handler;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public PublishPreliminaryResultsResponse publish(@PathVariable UUID electionId) {
        return PublishPreliminaryResultsResponse.from(handler.preliminary(electionId));
    }
}
