package TSE.GT.gestion.usecases.elections.updateelectiondates.http;

import TSE.GT.gestion.usecases.elections.updateelectiondates.core.UpdateElectionDatesHandler;
import TSE.GT.gestion.usecases.elections.updateelectiondates.core.UpdateElectionDatesCommand;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}/dates")
public class UpdateElectionDatesEndpoint {
    private final UpdateElectionDatesHandler handler;

    public UpdateElectionDatesEndpoint(UpdateElectionDatesHandler handler) {
        this.handler = handler;
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public UpdateElectionDatesResponse update(@PathVariable UUID electionId,
                           @Valid @RequestBody UpdateElectionDatesRequest request) {
        return UpdateElectionDatesResponse.from(handler.execute(electionId, new UpdateElectionDatesCommand(request.partyDeadline(),
                request.candidacyDeadline(), request.registrationDeadline(), request.votingStart(),
                request.votingEnd())));
    }
}
