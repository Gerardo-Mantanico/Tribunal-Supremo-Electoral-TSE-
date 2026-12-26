package TSE.votacion.results.usecases.getresults.core;

import TSE.votacion.results.core.moduleapi.ResultLineSummary;
import TSE.votacion.results.core.moduleapi.ResultsQueryApi;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class GetResultsHandler {
    private final ResultsQueryApi results;

    public GetResultsHandler(ResultsQueryApi results) {
        this.results = results;
    }

    public List<ResultLineSummary> preliminaryResults(UUID electionId) {
        return results.preliminaryResults(electionId);
    }

    public List<ResultLineSummary> finalResults(UUID electionId) {
        return results.finalResults(electionId);
    }
}
