package TSE.GT.identity.features.seedstaff;

import TSE.GT.identity.domain.Account;
import TSE.GT.identity.domain.AccountRepository;
import TSE.GT.identity.domain.PasswordHasher;
import TSE.GT.identity.domain.Role;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.Clock;

@Component
public class SeedStaffRunner implements ApplicationRunner {
    private final AccountRepository accounts;
    private final PasswordHasher passwordHasher;
    private final Clock clock;
    private final boolean enabled;

    public SeedStaffRunner(
            AccountRepository accounts,
            PasswordHasher passwordHasher,
            Clock clock,
            @Value("${identity.seed.enabled:false}") boolean enabled
    ) {
        this.accounts = accounts;
        this.passwordHasher = passwordHasher;
        this.clock = clock;
        this.enabled = enabled;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }

        // Staff seed data is enabled only through an explicit environment profile.
        createIfConfigured("ADMIN", Role.ADMIN);
        createIfConfigured("REVIEWER", Role.REVIEWER);
    }

    private void createIfConfigured(String prefix, Role role) {
        String login = System.getenv("IDENTITY_" + prefix + "_LOGIN");
        String password = System.getenv("IDENTITY_" + prefix + "_PASSWORD");
        String email = System.getenv("IDENTITY_" + prefix + "_EMAIL");
        if (login == null || password == null || email == null || accounts.findByLogin(login).isPresent()) {
            return;
        }

        accounts.save(Account.staff(login, email, passwordHasher.hash(password), role, clock.instant()));
    }
}
