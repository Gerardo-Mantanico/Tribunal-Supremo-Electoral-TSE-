package TSE.GT.gestion.usecases.venues.managetables.http;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
public record UpdateTableRequest(@NotBlank String code, @Min(1) int capacity) { }
