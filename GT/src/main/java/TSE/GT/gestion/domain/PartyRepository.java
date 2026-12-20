package TSE.GT.gestion.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PartyRepository {
    Party save(Party party);
    Optional<Party> findById(UUID id);
    List<Party> findByElection(UUID electionId);
    boolean existsActiveByName(UUID electionId, String name);
    boolean existsActiveByAcronym(UUID electionId, String acronym);
    boolean existsActiveByRepresentative(UUID electionId, String cui);
    boolean isApprovedLogo(UUID fileId);
}
