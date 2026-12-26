package TSE.GT.electorado.usecases.identity.citizenprofile.http;

import TSE.GT.electorado.usecases.identity.citizenprofile.core.CitizenProfile;
import TSE.GT.electorado.usecases.identity.citizenprofile.core.CitizenProfileHandler;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/citizens")
@PreAuthorize("hasRole('SERVICE')")
@Tag(name = "Interno")
public class CitizenProfileEndpoint {
    private final CitizenProfileHandler handler;

    public CitizenProfileEndpoint(CitizenProfileHandler handler) {
        this.handler = handler;
    }

    @GetMapping("/{cui}")
    public CitizenProfileResponse profile(@PathVariable @Pattern(regexp = "\\d{13}") String cui) {
        CitizenProfile profile = handler.execute(cui);
        return new CitizenProfileResponse(profile.cui(), profile.birthDate(), profile.enabled(),
                profile.departmentCode(), profile.municipalityCode(), profile.email());
    }
}
