package TSE.GT.venues.features.managecenters;
import jakarta.validation.constraints.NotBlank;
public record CreateCenterRequest(@NotBlank String code, @NotBlank String name, @NotBlank String address, @NotBlank String departmentCode, @NotBlank String municipalityCode) { }
