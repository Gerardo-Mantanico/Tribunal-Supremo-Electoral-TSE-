package TSE.votacion.results.usecases.publishresults.http;

import TSE.votacion.results.usecases.publishresults.core.PublishResultsHandler;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}/results/final/publish")
public class PublishFinalResultsEndpoint {
    private final PublishResultsHandler handler;

    public PublishFinalResultsEndpoint(PublishResultsHandler handler) {
        this.handler = handler;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public PublishFinalResultsResponse publish(@PathVariable UUID electionId) {
        return PublishFinalResultsResponse.from(handler.finalResults(electionId));
    }
}
