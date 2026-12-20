package TSE.GT.electorado.core.port.out;

import TSE.GT.electorado.domain.Account;

import java.util.Optional;

public interface AccountRepository {
    boolean existsByCui(String cui);

    boolean existsByEmail(String email);

    Optional<Account> findByLogin(String login);

    Optional<Account> findByCui(String cui);

    Account save(Account account);
}
