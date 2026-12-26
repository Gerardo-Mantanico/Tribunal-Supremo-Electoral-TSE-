package TSE.votacion.voting.usecases.castvote.http;

import TSE.votacion.platform.shared.security.CurrentUser;
import TSE.votacion.voting.usecases.castvote.core.CastVoteHandler;
import TSE.votacion.voting.usecases.castvote.core.CastVoteCommand;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}/vote")
public class CastVoteEndpoint {
    private final CastVoteHandler handler;
    public CastVoteEndpoint(CastVoteHandler handler) { this.handler=handler; }

    @PostMapping
    @PreAuthorize("hasRole('CITIZEN')")
    public ResponseEntity<CastVoteResponse> cast(@PathVariable UUID electionId, @Valid @RequestBody CastVoteRequest request) {
        CastVoteCommand command = new CastVoteCommand(request.selections().stream()
                .map(selection -> new CastVoteCommand.Selection(
                        selection.position(), selection.candidacyId(), selection.blank()))
                .toList());
        handler.execute(electionId, CurrentUser.requireCitizenCui(), command);
        return ResponseEntity.ok(CastVoteResponse.received(electionId));
    }
}
