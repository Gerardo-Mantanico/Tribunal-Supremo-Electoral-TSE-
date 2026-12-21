package TSE.GT.gestion.usecases.parties.registerparty.http;

import TSE.GT.gestion.usecases.parties.registerparty.core.RegisterPartyHandler;
import TSE.GT.gestion.usecases.parties.registerparty.core.RegisterPartyCommand;
import TSE.GT.gestion.domain.Party;
import TSE.GT.platform.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}/parties")
public class RegisterPartyEndpoint {
    private final RegisterPartyHandler handler;
    public RegisterPartyEndpoint(RegisterPartyHandler handler) { this.handler=handler; }

    @PostMapping
    @PreAuthorize("hasRole('CITIZEN')")
    public ResponseEntity<RegisterPartyResponse> register(@PathVariable UUID electionId, @Valid @RequestBody RegisterPartyRequest request) {
        Party party = handler.execute(electionId, CurrentUser.requireCitizenCui(),
                new RegisterPartyCommand(request.name(), request.acronym(), request.phone(),
                        request.logoFileId(), request.documentFileId()));
        return ResponseEntity.created(URI.create("/api/parties/" + party.id())).body(RegisterPartyResponse.from(party));
    }
}
