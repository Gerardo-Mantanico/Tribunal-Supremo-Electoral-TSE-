package TSE.GT.results.features.getresults;

import TSE.GT.results.api.ResultsQueryApi;
import TSE.GT.results.domain.ResultLine;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/public/elections/{electionId}/results")
public class GetResultsEndpoint {
    private final ResultsQueryApi results;
    public GetResultsEndpoint(ResultsQueryApi results) { this.results=results; }
    @GetMapping("/final") public List<ResultLine> finalResults(@PathVariable UUID electionId) { return results.finalResults(electionId); }
}
