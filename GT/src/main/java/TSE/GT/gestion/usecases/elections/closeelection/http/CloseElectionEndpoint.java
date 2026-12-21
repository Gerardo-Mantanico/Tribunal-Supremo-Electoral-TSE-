package TSE.GT.gestion.usecases.elections.closeelection.http;

import TSE.GT.gestion.usecases.elections.closeelection.core.CloseElectionHandler;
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
    public CloseElectionResponse close(@PathVariable UUID electionId) {
        return CloseElectionResponse.from(handler.execute(electionId));
    }
}
