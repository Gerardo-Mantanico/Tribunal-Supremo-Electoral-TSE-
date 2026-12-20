package TSE.GT.gestion.infrastructure.persistence.parties;

import TSE.GT.gestion.domain.Party;
import TSE.GT.gestion.domain.PartyRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class PartyRepositoryAdapter implements PartyRepository {
    private final PartyJpaRepository repository;
    public PartyRepositoryAdapter(PartyJpaRepository repository) { this.repository=repository; }
    public Party save(Party p) { return repository.save(PartyJpaEntity.fromDomain(p)).toDomain(); }
    public Optional<Party> findById(UUID id) { return repository.findById(id).map(PartyJpaEntity::toDomain); }
    public List<Party> findByElection(UUID electionId) { return repository.findByElectionId(electionId).stream().map(PartyJpaEntity::toDomain).toList(); }
    public boolean existsActiveByName(UUID e,String v) { return repository.existsActiveByName(e,v); }
    public boolean existsActiveByAcronym(UUID e,String v) { return repository.existsActiveByAcronym(e,v); }
    public boolean existsActiveByRepresentative(UUID e,String v) { return repository.existsActiveByRepresentative(e,v); }
    public boolean isApprovedLogo(UUID fileId) { return repository.existsApprovedWithLogo(fileId); }
}
