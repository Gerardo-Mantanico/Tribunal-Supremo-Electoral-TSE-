package TSE.GT.gestion.usecases.elections.closeelection.http;

import TSE.GT.gestion.usecases.elections.closeelection.core.CloseElectionHandler;
import TSE.GT.gestion.domain.Election;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}")
public class CloseElectionEndpoint {
    private final CloseElectionHandler handler;

    public CloseElectionEndpoint(CloseElectionHandler handler) {
        this.handler = handler;
    }

    @PostMapping("/close")
    @PreAuthorize("hasRole('ADMIN')")
    public Election close(@PathVariable UUID electionId) {
        return handler.execute(electionId);
    }
}
