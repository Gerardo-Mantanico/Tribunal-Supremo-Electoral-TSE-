package TSE.GT.voting.features.castvote;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}/vote")
public class CastVoteEndpoint {
    private final CastVoteHandler handler;
    public CastVoteEndpoint(CastVoteHandler handler) { this.handler=handler; }
    @PostMapping
    public ResponseEntity<CastVoteResponse> cast(@PathVariable UUID electionId, @Valid @RequestBody CastVoteRequest request) {
        return ResponseEntity.ok(handler.execute(electionId, request));
    }
}
