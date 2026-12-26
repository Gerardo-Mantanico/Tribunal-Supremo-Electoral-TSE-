package TSE.votacion.results.domain;

import java.util.List;
import java.util.UUID;

public interface ResultLineRepository {
    List<ResultLine> findByElectionId(UUID electionId);

    void replaceForElection(UUID electionId, List<ResultLine> lines);
}
