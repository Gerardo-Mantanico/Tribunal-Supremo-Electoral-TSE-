package TSE.GT.electorado.usecases.identity.registeraccount.core;

import TSE.GT.electorado.domain.Account;
import TSE.GT.electorado.core.port.out.AccountRepository;
import TSE.GT.electorado.core.port.out.PasswordHasher;
import TSE.GT.electorado.core.moduleapi.CitizenRegistry;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Locale;

@Service
public class RegisterAccountHandler {
    private static final int MINIMUM_AGE = 18;
    private final AccountRepository accounts;
    private final PasswordHasher passwordHasher;
    private final CitizenRegistry citizens;
    private final Clock clock;

    public RegisterAccountHandler(
            AccountRepository accounts,
            PasswordHasher passwordHasher,
            CitizenRegistry citizens,
            Clock clock
    ) {
        this.accounts = accounts;
        this.passwordHasher = passwordHasher;
        this.citizens = citizens;
        this.clock = clock;
    }

    @Transactional
    public RegisterAccountResult execute(RegisterAccountCommand command) {
        String email = command.email().trim().toLowerCase(Locale.ROOT);

        if (accounts.existsByCui(command.cui())) {
            throw new IllegalStateException("CUI already has an account");
        }
        if (accounts.existsByEmail(email)) {
            throw new IllegalStateException("Email already has an account");
        }

        CitizenRegistry.Citizen citizen = citizens.findByCui(command.cui())
                .orElseThrow(() -> new IllegalArgumentException("Citizen was not found"));
        if (!citizen.enabled()) {
            throw new IllegalArgumentException("El CUI existe en RENAP, pero el ciudadano está deshabilitado");
        }
        if (citizen.birthDate() == null) {
            throw new IllegalArgumentException("RENAP no devolvió la fecha de nacimiento del ciudadano");
        }
        if (citizen.birthDate().plusYears(MINIMUM_AGE).isAfter(LocalDate.now(clock))) {
            throw new IllegalArgumentException("El ciudadano debe tener al menos 18 años para registrarse");
        }

        Account account = Account.citizen(
                command.cui(),
                email,
                passwordHasher.hash(command.password()),
                clock.instant()
        );
        return RegisterAccountResult.from(accounts.save(account));
    }
}
