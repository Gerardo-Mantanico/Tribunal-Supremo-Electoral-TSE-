package TSE.GT.gestion.infrastructure.persistence.elections;

import TSE.GT.gestion.domain.Election;
import TSE.GT.gestion.domain.ElectionRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public class ElectionRepositoryAdapter implements ElectionRepository {
    private final ElectionJpaRepository repository;

    public ElectionRepositoryAdapter(ElectionJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Election save(Election election) {
        return repository.save(ElectionJpaEntity.fromDomain(election)).toDomain();
    }

    @Override
    public Optional<Election> findByCode(String code) {
        return repository.findByCode(code).map(ElectionJpaEntity::toDomain);
    }

    @Override
    public Optional<Election> findById(UUID id) {
        return repository.findById(id).map(ElectionJpaEntity::toDomain);
    }

    @Override
    public Optional<Election> findCurrentNonPublished() {
        return repository.findFirstByStateNot(TSE.GT.gestion.core.moduleapi.ElectionState.PUBLICADA)
                .map(ElectionJpaEntity::toDomain);
    }
}
