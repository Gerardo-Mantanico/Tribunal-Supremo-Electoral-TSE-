package TSE.GT.gestion.infrastructure.persistence.venues;

import TSE.GT.gestion.domain.VotingTable;
import TSE.GT.gestion.domain.VotingTableRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class VotingTableRepositoryAdapter implements VotingTableRepository {
    private final VotingTableJpaRepository repository;
    public VotingTableRepositoryAdapter(VotingTableJpaRepository repository) { this.repository=repository; }
    public VotingTable save(VotingTable t) { return repository.save(VotingTableJpaEntity.fromDomain(t)).toDomain(); }
    public Optional<VotingTable> findById(UUID id) { return repository.findById(id).map(VotingTableJpaEntity::toDomain); }
    public Optional<VotingTable> findByCenterIdAndCode(UUID c, String code) { return repository.findByCenterIdAndCode(c, code).map(VotingTableJpaEntity::toDomain); }
    public List<VotingTable> findByCenterId(UUID c) { return repository.findByCenterId(c).stream().map(VotingTableJpaEntity::toDomain).toList(); }
    public List<VotingTable> findByElectionId(UUID e) { return repository.findByElectionId(e).stream().map(VotingTableJpaEntity::toDomain).toList(); }
    public void deleteById(UUID id) { repository.deleteById(id); }
}
