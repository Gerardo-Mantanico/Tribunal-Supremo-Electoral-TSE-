package TSE.GT.platform.files.domain;

import java.util.Optional;
import java.util.UUID;

public interface StoredFileRepository {
    StoredFile save(StoredFile file);

    Optional<StoredFile> findById(UUID id);
}
