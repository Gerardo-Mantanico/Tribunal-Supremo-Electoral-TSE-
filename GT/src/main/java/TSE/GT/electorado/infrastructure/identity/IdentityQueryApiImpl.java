package TSE.GT.electorado.infrastructure.identity;

import TSE.GT.electorado.core.moduleapi.IdentityQueryApi;
import TSE.GT.electorado.core.port.out.AccountRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class IdentityQueryApiImpl implements IdentityQueryApi {
    private final AccountRepository accounts;

    public IdentityQueryApiImpl(AccountRepository accounts) {
        this.accounts = accounts;
    }

    @Override
    public boolean isCitizen(String cui) {
        return accounts.findByLogin(cui).isPresent();
    }

    @Override
    public Optional<CitizenAccount> findByCui(String cui) {
        return accounts.findByCui(cui)
                .map(account -> new CitizenAccount(account.cui(), account.login(), account.email()));
    }
}
