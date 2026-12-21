package TSE.GT.gestion.usecases.venues.managecenters.http;

import TSE.GT.gestion.usecases.venues.managecenters.core.CreateCenterHandler;
import TSE.GT.gestion.usecases.venues.managecenters.core.CreateCenterCommand;
import TSE.GT.gestion.domain.Center;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}/centers")
public class CreateCenterEndpoint {
    private final CreateCenterHandler handler;
    public CreateCenterEndpoint(CreateCenterHandler handler) { this.handler=handler; }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CreateCenterResponse> create(@PathVariable UUID electionId,@Valid @RequestBody CreateCenterRequest request) {
        Center center=handler.execute(electionId, new CreateCenterCommand(request.code(), request.name(),
                request.address(), request.departmentCode(), request.municipalityCode()));
        return ResponseEntity.created(URI.create("/api/centers/"+center.id())).body(CreateCenterResponse.from(center));
    }
}
