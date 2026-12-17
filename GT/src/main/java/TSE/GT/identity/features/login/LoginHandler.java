package TSE.GT.identity.features.login;

import TSE.GT.identity.domain.Account;
import TSE.GT.identity.domain.AccountRepository;
import TSE.GT.identity.domain.PasswordHasher;
import TSE.GT.identity.domain.TokenIssuer;
import org.springframework.stereotype.Service;

@Service
public class LoginHandler {
    private final AccountRepository accounts;
    private final PasswordHasher passwordHasher;
    private final TokenIssuer tokenIssuer;

    public LoginHandler(
            AccountRepository accounts,
            PasswordHasher passwordHasher,
            TokenIssuer tokenIssuer
    ) {
        this.accounts = accounts;
        this.passwordHasher = passwordHasher;
        this.tokenIssuer = tokenIssuer;
    }

    public LoginResponse execute(LoginRequest request) {
        Account account = accounts.findByLogin(request.login())
                .filter(value -> passwordHasher.matches(request.password(), value.passwordHash()))
                .orElseThrow(() -> new IllegalArgumentException("Invalid credentials"));
        return LoginResponse.bearer(tokenIssuer.issue(account));
    }
}
