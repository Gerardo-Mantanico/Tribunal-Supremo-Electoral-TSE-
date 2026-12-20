package TSE.GT.electorado.usecases.identity.registeraccount.http;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record RegisterAccountRequest(
        @NotBlank @Pattern(regexp = "\\d{13}") String cui,
        @NotBlank @Email String email,
        @NotBlank String password
) {
}
