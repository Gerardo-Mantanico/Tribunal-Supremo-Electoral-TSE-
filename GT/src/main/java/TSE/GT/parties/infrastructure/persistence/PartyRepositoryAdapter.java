package TSE.GT.parties.infrastructure.persistence;

import TSE.GT.parties.domain.Party;
import TSE.GT.parties.domain.PartyRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;
import java.util.UUID;

@Repository
public class PartyRepositoryAdapter implements PartyRepository {
    private final PartyJpaRepository repository;
    public PartyRepositoryAdapter(PartyJpaRepository repository) { this.repository=repository; }
    public Party save(Party p) { return repository.save(PartyJpaEntity.fromDomain(p)).toDomain(); }
    public Optional<Party> findById(UUID id) { return repository.findById(id).map(PartyJpaEntity::toDomain); }
    public boolean existsActiveByName(UUID e,String v) { return repository.existsActiveByName(e,v); }
    public boolean existsActiveByAcronym(UUID e,String v) { return repository.existsActiveByAcronym(e,v); }
    public boolean existsActiveByRepresentative(UUID e,String v) { return repository.existsActiveByRepresentative(e,v); }
}
