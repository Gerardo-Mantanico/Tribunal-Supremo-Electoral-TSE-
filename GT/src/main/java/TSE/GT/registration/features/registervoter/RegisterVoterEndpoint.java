package TSE.GT.registration.features.registervoter;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}/registration")
public class RegisterVoterEndpoint {
    private final RegisterVoterHandler handler;
    public RegisterVoterEndpoint(RegisterVoterHandler handler) { this.handler = handler; }

    @PostMapping
    public ResponseEntity<RegisterVoterResponse> register(@PathVariable UUID electionId,
                                                            @Valid @RequestBody RegisterVoterRequest request) {
        RegisterVoterResponse response = handler.execute(electionId, request);
        return ResponseEntity.created(URI.create("/api/elections/" + electionId + "/registration/me")).body(response);
    }
}
