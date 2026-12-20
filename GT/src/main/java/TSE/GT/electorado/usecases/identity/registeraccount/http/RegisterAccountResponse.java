package TSE.GT.electorado.usecases.identity.registeraccount.http;

import java.util.UUID;

public record RegisterAccountResponse(UUID id, String cui, String email, String role) {
}
