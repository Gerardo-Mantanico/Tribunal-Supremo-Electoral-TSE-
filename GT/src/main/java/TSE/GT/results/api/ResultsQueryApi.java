package TSE.GT.results.api;

import TSE.GT.results.domain.ResultLine;

import java.util.List;
import java.util.UUID;

public interface ResultsQueryApi {
    List<ResultLine> finalResults(UUID electionId);
}
