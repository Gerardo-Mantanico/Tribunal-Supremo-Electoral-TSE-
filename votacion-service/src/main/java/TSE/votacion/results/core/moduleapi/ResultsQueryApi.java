package TSE.votacion.results.core.moduleapi;

import java.util.List;
import java.util.UUID;

public interface ResultsQueryApi {
    List<ResultLineSummary> finalResults(UUID electionId);

    List<ResultLineSummary> preliminaryResults(UUID electionId);
}
