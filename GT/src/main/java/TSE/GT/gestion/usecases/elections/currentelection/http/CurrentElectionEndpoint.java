package TSE.GT.gestion.usecases.elections.currentelection.http;

import TSE.GT.gestion.domain.Election;
import TSE.GT.gestion.usecases.elections.currentelection.core.CurrentElectionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/public/elections/current")
public class CurrentElectionEndpoint {
    private final CurrentElectionHandler handler;

    public CurrentElectionEndpoint(CurrentElectionHandler handler) {
        this.handler = handler;
    }

    @GetMapping
    public Election current() {
        return handler.execute();
    }
}
