package TSE.GT.gestion.usecases.venues.managetables.http;

import TSE.GT.gestion.usecases.venues.managetables.core.CreateTableHandler;
import TSE.GT.gestion.usecases.venues.managetables.core.CreateTableCommand;
import TSE.GT.gestion.domain.VotingTable;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/centers/{centerId}/tables")
public class CreateTableEndpoint {
    private final CreateTableHandler handler;
    public CreateTableEndpoint(CreateTableHandler handler) { this.handler=handler; }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CreateTableResponse> create(@PathVariable UUID centerId,@Valid @RequestBody CreateTableRequest request) {
        VotingTable table=handler.execute(centerId, new CreateTableCommand(request.code(), request.capacity()));
        return ResponseEntity.created(URI.create("/api/tables/"+table.id())).body(CreateTableResponse.from(table));
    }
}
