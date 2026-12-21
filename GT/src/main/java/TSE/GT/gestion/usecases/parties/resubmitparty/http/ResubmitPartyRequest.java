package TSE.GT.gestion.usecases.parties.resubmitparty.http;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public record ResubmitPartyRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Size(max = 10) String acronym,
        @Pattern(regexp = "[0-9]{8}") String phone,
        @NotNull UUID logoFileId,
        @NotNull UUID documentFileId
) { }
