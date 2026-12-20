package TSE.GT.gestion.usecases.elections.getelection.http;

import TSE.GT.gestion.domain.Election;
import TSE.GT.gestion.usecases.elections.getelection.core.GetElectionHandler;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}")
public class GetElectionEndpoint {
    private final GetElectionHandler handler;

    public GetElectionEndpoint(GetElectionHandler handler) {
        this.handler = handler;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public Election get(@PathVariable UUID electionId) {
        return handler.execute(electionId);
    }
}
