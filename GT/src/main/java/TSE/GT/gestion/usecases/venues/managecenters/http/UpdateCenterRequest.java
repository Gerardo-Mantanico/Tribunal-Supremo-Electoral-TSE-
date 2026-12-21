package TSE.GT.gestion.usecases.venues.managecenters.http;
import jakarta.validation.constraints.NotBlank;
public record UpdateCenterRequest(@NotBlank String code, @NotBlank String name, @NotBlank String address, @NotBlank String departmentCode, @NotBlank String municipalityCode) { }
