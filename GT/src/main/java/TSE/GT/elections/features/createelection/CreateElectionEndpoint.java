package TSE.GT.elections.features.createelection;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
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
    public ResponseEntity<CreateElectionResponse> create(@Valid @RequestBody CreateElectionRequest request) {
        CreateElectionResponse response = handler.execute(request);
        return ResponseEntity.created(URI.create("/elections/" + response.code())).body(response);
    }
}
