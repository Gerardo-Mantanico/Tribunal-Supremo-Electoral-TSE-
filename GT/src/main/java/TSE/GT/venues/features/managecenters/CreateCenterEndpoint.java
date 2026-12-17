package TSE.GT.venues.features.managecenters;
import TSE.GT.venues.domain.Center;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}/centers")
public class CreateCenterEndpoint {
    private final CreateCenterHandler handler;
    public CreateCenterEndpoint(CreateCenterHandler handler) { this.handler=handler; }
    @PostMapping public ResponseEntity<Center> create(@PathVariable UUID electionId,@Valid @RequestBody CreateCenterRequest request) {
        Center center=handler.execute(electionId,request); return ResponseEntity.created(URI.create("/api/centers/"+center.id())).body(center);
    }
}
