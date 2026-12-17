package TSE.GT.candidacies.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CandidacyRepository {
    Candidacy save(Candidacy candidacy);
    Optional<Candidacy> findById(UUID id);
    List<Candidacy> findByElection(UUID electionId, Candidacy.Status status, Position position, String municipalityCode);
    boolean existsActiveForCandidate(UUID electionId, String cui);
}
