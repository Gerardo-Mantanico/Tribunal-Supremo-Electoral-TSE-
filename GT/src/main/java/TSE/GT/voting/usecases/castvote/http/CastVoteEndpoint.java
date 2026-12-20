package TSE.GT.voting.usecases.castvote.http;

import TSE.GT.platform.shared.security.CurrentUser;
import TSE.GT.voting.usecases.castvote.core.CastVoteHandler;
import TSE.GT.voting.usecases.castvote.core.CastVoteCommand;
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
        var result = handler.execute(electionId, CurrentUser.requireCitizenCui(), command);
        return ResponseEntity.ok(new CastVoteResponse(result.ballotId()));
    }
}
