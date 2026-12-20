package TSE.GT.gestion.domain;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CenterRepository {
    Center save(Center center);
    Optional<Center> findById(UUID id);
    Optional<Center> findByElectionIdAndCode(UUID electionId, String code);
    List<Center> findByElectionId(UUID electionId);
    boolean existsByElectionIdAndMunicipalityCode(UUID electionId, String municipalityCode);
    void deleteById(UUID id);
}
