package TSE.GT.identity.domain;

import java.util.Optional;

public interface AccountRepository {
    boolean existsByCui(String cui);

    boolean existsByEmail(String email);

    Optional<Account> findByLogin(String login);

    Account save(Account account);
}
