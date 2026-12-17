package TSE.GT.parties.features.registerparty;
import TSE.GT.parties.domain.Party;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}/parties")
public class RegisterPartyEndpoint {
    private final RegisterPartyHandler handler;
    public RegisterPartyEndpoint(RegisterPartyHandler handler) { this.handler=handler; }
    @PostMapping public ResponseEntity<Party> register(@PathVariable UUID electionId,@Valid @RequestBody RegisterPartyRequest request) {
        Party party=handler.execute(electionId,request); return ResponseEntity.created(URI.create("/api/parties/"+party.id())).body(party);
    }
}
