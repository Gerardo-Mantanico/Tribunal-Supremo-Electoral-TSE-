package TSE.GT.results.usecases.getresults.http;

import TSE.GT.results.core.moduleapi.ResultLineSummary;
import TSE.GT.results.usecases.getresults.core.GetResultsHandler;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/public/elections/{electionId}/results")
public class GetResultsEndpoint {
    private final GetResultsHandler handler;
    public GetResultsEndpoint(GetResultsHandler handler) { this.handler=handler; }

    @GetMapping("/preliminary")
    public List<ResultLineSummary> preliminaryResults(@PathVariable UUID electionId) {
        return handler.preliminaryResults(electionId);
    }

    @GetMapping("/final")
    public List<ResultLineSummary> finalResults(@PathVariable UUID electionId) {
        return handler.finalResults(electionId);
    }
}
