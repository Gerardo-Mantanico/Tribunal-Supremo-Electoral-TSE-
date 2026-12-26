package TSE.votacion.voting.domain;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface BallotRepository {
    Ballot save(Ballot ballot);

    long countByElection(UUID electionId);

    List<Ballot> findByElection(UUID electionId);

    Map<String, Long> countByMunicipality(UUID electionId);
}
