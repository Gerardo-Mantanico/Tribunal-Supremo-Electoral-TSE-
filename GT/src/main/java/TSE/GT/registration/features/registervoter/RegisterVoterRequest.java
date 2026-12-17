package TSE.GT.registration.features.registervoter;

import jakarta.validation.constraints.NotBlank;

public record RegisterVoterRequest(
        @NotBlank String cui,
        @NotBlank String departmentCode,
        @NotBlank String municipalityCode
) { }
