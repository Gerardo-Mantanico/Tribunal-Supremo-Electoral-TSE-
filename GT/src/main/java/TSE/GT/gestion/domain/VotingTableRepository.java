package TSE.GT.gestion.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VotingTableRepository {
    VotingTable save(VotingTable table);
    Optional<VotingTable> findById(UUID id);
    Optional<VotingTable> findByCenterIdAndCode(UUID centerId, String code);
    List<VotingTable> findByCenterId(UUID centerId);
    List<VotingTable> findByElectionId(UUID electionId);
    void deleteById(UUID id);
}
