package TSE.GT.gestion.usecases.elections.scheduleelection.http;

import TSE.GT.gestion.usecases.elections.scheduleelection.core.ScheduleElectionHandler;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}")
public class ScheduleElectionEndpoint {
    private final ScheduleElectionHandler handler;

    public ScheduleElectionEndpoint(ScheduleElectionHandler handler) {
        this.handler = handler;
    }

    @PostMapping("/schedule")
    @PreAuthorize("hasRole('ADMIN')")
    public ScheduleElectionResponse schedule(@PathVariable UUID electionId) {
        return ScheduleElectionResponse.from(handler.execute(electionId));
    }
}
