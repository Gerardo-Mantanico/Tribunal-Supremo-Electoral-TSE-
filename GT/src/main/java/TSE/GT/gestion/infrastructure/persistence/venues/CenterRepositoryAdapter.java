package TSE.GT.gestion.infrastructure.persistence.venues;

import TSE.GT.gestion.domain.Center;
import TSE.GT.gestion.domain.CenterRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class CenterRepositoryAdapter implements CenterRepository {
    private final CenterJpaRepository repository;
    public CenterRepositoryAdapter(CenterJpaRepository repository) { this.repository=repository; }
    public Center save(Center c) { return repository.save(CenterJpaEntity.fromDomain(c)).toDomain(); }
    public Optional<Center> findById(UUID id) { return repository.findById(id).map(CenterJpaEntity::toDomain); }
    public Optional<Center> findByElectionIdAndCode(UUID e, String code) { return repository.findByElectionIdAndCode(e, code).map(CenterJpaEntity::toDomain); }
    public List<Center> findByElectionId(UUID e) { return repository.findByElectionId(e).stream().map(CenterJpaEntity::toDomain).toList(); }
    public boolean existsByElectionIdAndMunicipalityCode(UUID e, String m) { return repository.existsByElectionIdAndMunicipalityCode(e, m); }
    public void deleteById(UUID id) { repository.deleteById(id); }
}
