package TSE.GT.platform.files.infrastructure.persistence;

import TSE.GT.platform.files.domain.*;
import org.springframework.stereotype.Repository;
import java.util.*;

@Repository
public class StoredFileRepositoryAdapter implements StoredFileRepository {
    private final StoredFileJpaRepository repository;
    public StoredFileRepositoryAdapter(StoredFileJpaRepository repository) { this.repository=repository; }
    public StoredFile save(StoredFile f) { return repository.save(StoredFileJpaEntity.fromDomain(f)).toDomain(); }
    public Optional<StoredFile> findById(UUID id) { return repository.findById(id).map(StoredFileJpaEntity::toDomain); }
    public List<StoredFile> findAll() { return repository.findAll().stream().map(StoredFileJpaEntity::toDomain).toList(); }
}
