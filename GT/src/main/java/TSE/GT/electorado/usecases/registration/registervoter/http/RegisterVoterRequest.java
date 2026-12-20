package TSE.GT.electorado.usecases.registration.registervoter.http;

import jakarta.validation.constraints.NotBlank;

public record RegisterVoterRequest(
        @NotBlank String departmentCode,
        @NotBlank String municipalityCode
) { }
