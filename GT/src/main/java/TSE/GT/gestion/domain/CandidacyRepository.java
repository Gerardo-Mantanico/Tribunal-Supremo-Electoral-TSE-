package TSE.GT.gestion.domain;

import TSE.GT.gestion.core.moduleapi.Position;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CandidacyRepository {
    Candidacy save(Candidacy candidacy);
    Optional<Candidacy> findById(UUID id);
    List<Candidacy> findByElection(UUID electionId, Candidacy.Status status, Position position, String municipalityCode);
    boolean existsActiveForCandidate(UUID electionId, String cui);
    boolean existsActiveForPartyAndPosition(UUID electionId, UUID partyId, Position position);
    boolean existsActiveForPartyAndPositionAndMunicipality(UUID electionId, UUID partyId, Position position, String municipalityCode);
    boolean isApprovedPhoto(UUID fileId);
}
