package TSE.votacion.results.usecases.getresults.http;

import TSE.votacion.results.core.moduleapi.ResultLineSummary;
import TSE.votacion.results.usecases.getresults.core.GetResultsHandler;

import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/public/elections/{electionId}/results/preliminary")
public class GetPreliminaryResultsEndpoint {
    private final GetResultsHandler handler;

    public GetPreliminaryResultsEndpoint(GetResultsHandler handler) {
        this.handler = handler;
    }

    @GetMapping
    public List<ResultLineSummary> preliminaryResults(@PathVariable UUID electionId) {
        return handler.preliminaryResults(electionId);
    }
}
