package TSE.GT.venues.features.managetables;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
public record CreateTableRequest(@NotBlank String code, @Min(1) int capacity) { }
