package TSE.GT.parties.features.registerparty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.UUID;
public record RegisterPartyRequest(@NotBlank String name,@NotBlank String acronym,@Pattern(regexp="[0-9]{8}") String phone,@NotNull UUID logoFileId,@NotNull UUID documentFileId,@NotBlank String representativeCui) { }
