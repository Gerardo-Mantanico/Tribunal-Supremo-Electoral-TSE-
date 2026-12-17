package TSE.GT.identity.infrastructure.persistence;

import TSE.GT.identity.domain.Account;
import TSE.GT.identity.domain.AccountRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class AccountRepositoryAdapter implements AccountRepository {
    private final AccountJpaRepository repository;

    public AccountRepositoryAdapter(AccountJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean existsByCui(String cui) {
        return repository.existsByCui(cui);
    }

    @Override
    public boolean existsByEmail(String email) {
        return repository.existsByEmail(email);
    }

    @Override
    public Optional<Account> findByLogin(String login) {
        return repository.findByLogin(login).map(AccountJpaEntity::toDomain);
    }

    @Override
    public Account save(Account account) {
        return repository.save(AccountJpaEntity.fromDomain(account)).toDomain();
    }
}
