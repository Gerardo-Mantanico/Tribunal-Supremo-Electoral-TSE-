package TSE.votacion.results.usecases.participation.http;

import org.springframework.web.bind.annotation.*;
import TSE.votacion.results.usecases.participation.core.ParticipationHandler;
import TSE.votacion.results.usecases.participation.core.ParticipationResponse;

import java.util.UUID;

@RestController
@RequestMapping("/public/elections/{electionId}/participation")
public class ParticipationEndpoint {
    private final ParticipationHandler handler;

    public ParticipationEndpoint(ParticipationHandler handler) {
        this.handler = handler;
    }

    @GetMapping
    public ParticipationResponse participation(
            @PathVariable UUID electionId,
            @RequestParam(defaultValue = "NACIONAL") String level,
            @RequestParam(required = false) String code) {
        return handler.execute(electionId, level, code);
    }
}
