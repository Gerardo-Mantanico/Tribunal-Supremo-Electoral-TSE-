package TSE.GT.electorado.usecases.identity.login.core;

import org.springframework.security.authentication.BadCredentialsException;
import TSE.GT.electorado.domain.Account;
import TSE.GT.electorado.core.port.out.AccountRepository;
import TSE.GT.electorado.core.port.out.PasswordHasher;
import TSE.GT.electorado.core.port.out.TokenIssuer;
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

    public LoginResult execute(LoginCommand command) {
        Account account = accounts.findByLogin(command.login())
                .filter(value -> passwordHasher.matches(command.password(), value.passwordHash()))
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        return LoginResult.bearer(tokenIssuer.issue(account));
    }
}
