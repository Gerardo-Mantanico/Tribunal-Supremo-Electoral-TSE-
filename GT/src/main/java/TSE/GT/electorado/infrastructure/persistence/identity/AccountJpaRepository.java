package TSE.GT.electorado.infrastructure.persistence.identity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AccountJpaRepository extends JpaRepository<AccountJpaEntity, UUID> {
    boolean existsByCui(String cui);

    boolean existsByEmail(String email);

    Optional<AccountJpaEntity> findByLogin(String login);

    Optional<AccountJpaEntity> findByCui(String cui);
}
