package TSE.GT.platform.files.infrastructure.persistence;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;
public interface StoredFileJpaRepository extends JpaRepository<StoredFileJpaEntity, UUID> { }
