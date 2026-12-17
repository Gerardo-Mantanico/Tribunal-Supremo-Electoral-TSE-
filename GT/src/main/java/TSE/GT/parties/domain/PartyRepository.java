package TSE.GT.parties.domain;

import java.util.Optional;
import java.util.UUID;

public interface PartyRepository {
    Party save(Party party);
    Optional<Party> findById(UUID id);
    boolean existsActiveByName(UUID electionId, String name);
    boolean existsActiveByAcronym(UUID electionId, String acronym);
    boolean existsActiveByRepresentative(UUID electionId, String cui);
}
