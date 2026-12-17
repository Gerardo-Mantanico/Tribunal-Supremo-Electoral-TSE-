package TSE.GT.identity.infrastructure;

import TSE.GT.identity.api.IdentityQueryApi;
import TSE.GT.identity.domain.AccountRepository;
import org.springframework.stereotype.Component;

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
}
