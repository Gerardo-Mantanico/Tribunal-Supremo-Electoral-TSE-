package TSE.GT.gestion.usecases.elections.openelection.http;

import TSE.GT.gestion.usecases.elections.openelection.core.OpenElectionHandler;
import TSE.GT.gestion.domain.Election;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}")
public class OpenElectionEndpoint {
    private final OpenElectionHandler handler;

    public OpenElectionEndpoint(OpenElectionHandler handler) {
        this.handler = handler;
    }

    @PostMapping("/open")
    @PreAuthorize("hasRole('ADMIN')")
    public Election open(@PathVariable UUID electionId) {
        return handler.execute(electionId);
    }
}
