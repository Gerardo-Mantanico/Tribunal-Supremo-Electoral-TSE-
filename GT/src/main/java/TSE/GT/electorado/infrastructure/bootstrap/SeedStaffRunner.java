package TSE.GT.electorado.infrastructure.bootstrap;

import TSE.GT.electorado.domain.Account;
import TSE.GT.electorado.core.port.out.AccountRepository;
import TSE.GT.electorado.core.port.out.PasswordHasher;
import TSE.GT.electorado.domain.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.Clock;

@Component
public class SeedStaffRunner implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(SeedStaffRunner.class);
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
        if (isBlank(login) || isBlank(password) || isBlank(email)) {
            log.warn("Staff account {} not created: IDENTITY_{}_LOGIN, _PASSWORD and _EMAIL are required", role, prefix);
            return;
        }
        if (accounts.findByLogin(login).isPresent()) {
            return;
        }

        accounts.save(Account.staff(login, email, passwordHasher.hash(password), role, clock.instant()));
        log.info("Staff account '{}' created with role {}", login, role);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
