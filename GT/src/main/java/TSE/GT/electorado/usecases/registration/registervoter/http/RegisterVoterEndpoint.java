package TSE.GT.electorado.usecases.registration.registervoter.http;

import TSE.GT.electorado.usecases.registration.registervoter.core.RegisterVoterCommand;
import TSE.GT.electorado.usecases.registration.registervoter.core.RegisterVoterHandler;
import TSE.GT.electorado.usecases.registration.registervoter.core.RegisterVoterResult;
import TSE.GT.platform.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}/registration")
public class RegisterVoterEndpoint {
    private final RegisterVoterHandler handler;
    public RegisterVoterEndpoint(RegisterVoterHandler handler) { this.handler = handler; }

    @PostMapping
    @PreAuthorize("hasRole('CITIZEN')")
    public ResponseEntity<RegisterVoterResponse> register(@PathVariable UUID electionId,
                                                            @Valid @RequestBody RegisterVoterRequest request) {
        RegisterVoterResult result = handler.execute(new RegisterVoterCommand(
                electionId, CurrentUser.requireCitizenCui(), request.departmentCode(), request.municipalityCode()));
        RegisterVoterResponse response = RegisterVoterResponse.from(result);
        return ResponseEntity.created(URI.create("/api/elections/" + electionId + "/registration/me")).body(response);
    }
}
