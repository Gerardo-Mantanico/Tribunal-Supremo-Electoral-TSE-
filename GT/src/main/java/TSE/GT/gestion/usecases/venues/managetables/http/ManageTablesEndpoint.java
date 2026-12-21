package TSE.GT.gestion.usecases.venues.managetables.http;

import TSE.GT.gestion.domain.VotingTable;
import TSE.GT.gestion.usecases.venues.managetables.core.CreateTableCommand;
import TSE.GT.gestion.usecases.venues.managetables.core.DeleteTableHandler;
import TSE.GT.gestion.usecases.venues.managetables.core.UpdateTableHandler;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/tables/{tableId}")
public class ManageTablesEndpoint {
    private final UpdateTableHandler update;
    private final DeleteTableHandler delete;

    public ManageTablesEndpoint(UpdateTableHandler update, DeleteTableHandler delete) {
        this.update = update;
        this.delete = delete;
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public VotingTable update(@PathVariable UUID tableId, @Valid @RequestBody CreateTableRequest request) {
        return update.execute(tableId, new CreateTableCommand(request.code(), request.capacity()));
    }

    @DeleteMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable UUID tableId) {
        delete.execute(tableId);
        return ResponseEntity.noContent().build();
    }
}
