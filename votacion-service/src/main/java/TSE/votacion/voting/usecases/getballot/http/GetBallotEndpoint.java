package TSE.votacion.voting.usecases.getballot.http;

import TSE.votacion.voting.usecases.getballot.core.GetBallotHandler;
import TSE.votacion.voting.usecases.getballot.core.GetBallotResult;
import TSE.votacion.replica.core.moduleapi.BallotApi;
import TSE.votacion.platform.shared.security.CurrentUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}/ballot")
public class GetBallotEndpoint {
    private final GetBallotHandler handler;

    public GetBallotEndpoint(GetBallotHandler handler) {
        this.handler = handler;
    }

    @GetMapping
    @PreAuthorize("hasRole('CITIZEN')")
    public BallotResponse ballot(@PathVariable UUID electionId) {
        GetBallotResult result = handler.execute(electionId, CurrentUser.requireCitizenCui());
        return new BallotResponse(result.electionId(), result.municipalityCode(), result.entries());
    }

    public record BallotResponse(UUID electionId, String municipalityCode, List<BallotApi.BallotEntry> entries) { }
}
