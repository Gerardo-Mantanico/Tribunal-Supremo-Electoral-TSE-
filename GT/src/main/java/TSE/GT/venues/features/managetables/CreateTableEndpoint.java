package TSE.GT.venues.features.managetables;
import TSE.GT.venues.domain.VotingTable;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/centers/{centerId}/tables")
public class CreateTableEndpoint {
    private final CreateTableHandler handler;
    public CreateTableEndpoint(CreateTableHandler handler) { this.handler=handler; }
    @PostMapping public ResponseEntity<VotingTable> create(@PathVariable UUID centerId,@Valid @RequestBody CreateTableRequest request) {
        VotingTable table=handler.execute(centerId,request); return ResponseEntity.created(URI.create("/api/tables/"+table.id())).body(table);
    }
}
