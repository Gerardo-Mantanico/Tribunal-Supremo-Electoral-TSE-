package TSE.GT.identity.features.registeraccount;

import TSE.GT.identity.domain.Account;
import TSE.GT.identity.domain.AccountRepository;
import TSE.GT.identity.domain.PasswordHasher;
import TSE.GT.renap.api.CitizenRegistry;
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
    public RegisterAccountResponse execute(RegisterAccountRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        if (accounts.existsByCui(request.cui())) {
            throw new IllegalStateException("CUI already has an account");
        }
        if (accounts.existsByEmail(email)) {
            throw new IllegalStateException("Email already has an account");
        }

        CitizenRegistry.Citizen citizen = citizens.findByCui(request.cui())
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
                request.cui(),
                email,
                passwordHasher.hash(request.password()),
                clock.instant()
        );
        return RegisterAccountResponse.from(accounts.save(account));
    }
}
