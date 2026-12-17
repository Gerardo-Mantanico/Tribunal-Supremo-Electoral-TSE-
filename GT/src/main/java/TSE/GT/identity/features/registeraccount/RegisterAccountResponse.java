package TSE.GT.identity.features.registeraccount;

import TSE.GT.identity.domain.Account;

import java.util.UUID;

public record RegisterAccountResponse(UUID id, String cui, String email, String role) {
    static RegisterAccountResponse from(Account account) {
        return new RegisterAccountResponse(
                account.id(), account.cui(), account.email(), account.role().name());
    }
}
