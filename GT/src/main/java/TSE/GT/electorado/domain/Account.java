package TSE.GT.electorado.domain;

import java.time.Instant;
import java.util.UUID;

public record Account(
        UUID id,
        String login,
        String cui,
        String email,
        String passwordHash,
        Role role,
        Instant createdAt
) {
    public static Account citizen(String cui, String email, String passwordHash, Instant createdAt) {
        return new Account(UUID.randomUUID(), cui, cui, email, passwordHash, Role.CITIZEN, createdAt);
    }

    public static Account staff(String login, String email, String passwordHash, Role role, Instant createdAt) {
        if (role == Role.CITIZEN) {
            throw new IllegalArgumentException("Staff accounts cannot use the CITIZEN role");
        }
        return new Account(UUID.randomUUID(), login, null, email, passwordHash, role, createdAt);
    }
}
