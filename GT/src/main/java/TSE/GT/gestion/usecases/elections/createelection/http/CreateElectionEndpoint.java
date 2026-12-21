package TSE.GT.gestion.usecases.elections.createelection.http;

import TSE.GT.gestion.usecases.elections.createelection.core.CreateElectionHandler;
import TSE.GT.gestion.usecases.elections.createelection.core.CreateElectionCommand;
import TSE.GT.gestion.domain.Election;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/elections")
public class CreateElectionEndpoint {
    private final CreateElectionHandler handler;

    public CreateElectionEndpoint(CreateElectionHandler handler) {
        this.handler = handler;
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CreateElectionResponse> create(@Valid @RequestBody CreateElectionRequest request) {
        Election election = handler.execute(new CreateElectionCommand(request.code(), request.name(),
                request.partyDeadline(), request.candidacyDeadline(), request.registrationDeadline(),
                request.votingStart(), request.votingEnd()));
        CreateElectionResponse response = CreateElectionResponse.from(election);
        return ResponseEntity.created(URI.create("/elections/" + response.code())).body(response);
    }
}
