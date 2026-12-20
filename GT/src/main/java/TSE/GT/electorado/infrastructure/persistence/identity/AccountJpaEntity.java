package TSE.GT.electorado.infrastructure.persistence.identity;

import TSE.GT.electorado.domain.Account;
import TSE.GT.electorado.domain.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "account", schema = "identity")
public class AccountJpaEntity {
    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 40)
    private String login;

    @Column(unique = true, length = 13)
    private String cui;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private Role role;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AccountJpaEntity() {
    }

    private AccountJpaEntity(Account account) {
        this.id = account.id();
        this.login = account.login();
        this.cui = account.cui();
        this.email = account.email();
        this.passwordHash = account.passwordHash();
        this.role = account.role();
        this.createdAt = account.createdAt();
    }

    static AccountJpaEntity fromDomain(Account account) {
        return new AccountJpaEntity(account);
    }

    Account toDomain() {
        return new Account(id, login, cui, email, passwordHash, role, createdAt);
    }
}
