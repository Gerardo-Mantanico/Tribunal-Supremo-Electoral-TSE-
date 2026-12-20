package TSE.GT.electorado.usecases.identity.registeraccount.core;

import TSE.GT.electorado.domain.Account;

import java.util.UUID;

public record RegisterAccountResult(UUID id, String cui, String email, String role) {
    public static RegisterAccountResult from(Account account) {
        return new RegisterAccountResult(account.id(), account.cui(), account.email(), account.role().name());
    }
}
