package TSE.GT.electorado.usecases.identity.login.http;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(@NotBlank String login, @NotBlank String password) {
}
