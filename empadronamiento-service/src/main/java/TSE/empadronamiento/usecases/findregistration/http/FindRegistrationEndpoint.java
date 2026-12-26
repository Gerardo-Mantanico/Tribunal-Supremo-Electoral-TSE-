package TSE.empadronamiento.usecases.findregistration.http;

import TSE.empadronamiento.domain.Cui;
import TSE.empadronamiento.domain.VoterRegistration;
import TSE.empadronamiento.usecases.findregistration.core.FindRegistrationHandler;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/internal/elections/{electionId}/registrations/{cui}")
@PreAuthorize("hasRole('SERVICE')")
@Tag(name = "Interno")
public class FindRegistrationEndpoint {
    private final FindRegistrationHandler handler;

    public FindRegistrationEndpoint(FindRegistrationHandler handler) {
        this.handler = handler;
    }

    @GetMapping
    public RegistrationSummary find(@PathVariable UUID electionId, @PathVariable String cui) {
        VoterRegistration registration = handler.execute(electionId, new Cui(cui));
        return new RegistrationSummary(registration.electionId(), registration.citizen().value(),
                registration.seat().tableId(), registration.seat().centerId(), registration.seat().departmentCode(),
                registration.seat().municipality().value(), registration.registeredAt());
    }

    public record RegistrationSummary(UUID electionId, String citizenCui, UUID tableId, UUID centerId,
                                      String departmentCode, String municipalityCode, Instant registeredAt) {
    }
}
