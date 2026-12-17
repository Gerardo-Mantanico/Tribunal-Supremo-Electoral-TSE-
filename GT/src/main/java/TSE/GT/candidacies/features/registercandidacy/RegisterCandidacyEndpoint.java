package TSE.GT.candidacies.features.registercandidacy;

import TSE.GT.candidacies.domain.Candidacy;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}/candidacies")
public class RegisterCandidacyEndpoint {
    private final RegisterCandidacyHandler handler;
    public RegisterCandidacyEndpoint(RegisterCandidacyHandler handler) { this.handler=handler; }
    @PostMapping public ResponseEntity<Candidacy> register(@PathVariable UUID electionId,@Valid @RequestBody RegisterCandidacyRequest request) { Candidacy c=handler.execute(electionId,request); return ResponseEntity.created(URI.create("/api/candidacies/"+c.id())).body(c); }
}
