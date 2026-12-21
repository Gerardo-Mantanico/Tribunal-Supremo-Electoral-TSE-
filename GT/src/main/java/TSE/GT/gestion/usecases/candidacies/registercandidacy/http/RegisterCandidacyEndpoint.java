package TSE.GT.gestion.usecases.candidacies.registercandidacy.http;

import TSE.GT.gestion.usecases.candidacies.registercandidacy.core.RegisterCandidacyHandler;
import TSE.GT.gestion.usecases.candidacies.registercandidacy.core.RegisterCandidacyCommand;
import TSE.GT.gestion.domain.Candidacy;
import TSE.GT.platform.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}/candidacies")
public class RegisterCandidacyEndpoint {
    private final RegisterCandidacyHandler handler;
    public RegisterCandidacyEndpoint(RegisterCandidacyHandler handler) { this.handler=handler; }
    @PostMapping
    @PreAuthorize("hasRole('CITIZEN')")
    public ResponseEntity<RegisterCandidacyResponse> register(@PathVariable UUID electionId,@Valid @RequestBody RegisterCandidacyRequest request) {
        Candidacy c=handler.execute(electionId, CurrentUser.requireCitizenCui(),
                new RegisterCandidacyCommand(request.partyId(), request.candidateCui(), request.candidateName(),
                        request.position(), request.municipalityCode(), request.photoFileId(), request.legalDocFileId()));
        return ResponseEntity.created(URI.create("/api/candidacies/"+c.id())).body(RegisterCandidacyResponse.from(c));
    }
}
