package TSE.GT.gestion.usecases.venues.managetables.http;

import TSE.GT.gestion.usecases.venues.managetables.core.DeleteTableHandler;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/tables/{tableId}")
public class DeleteTableEndpoint {
    private final DeleteTableHandler handler;

    public DeleteTableEndpoint(DeleteTableHandler handler) {
        this.handler = handler;
    }

    @DeleteMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable UUID tableId) {
        handler.execute(tableId);
        return ResponseEntity.noContent().build();
    }
}
