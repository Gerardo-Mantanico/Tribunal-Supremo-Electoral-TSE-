package TSE.GT.gestion.usecases.venues.managecenters.http;

import TSE.GT.gestion.usecases.venues.managecenters.core.DeleteCenterHandler;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/centers/{centerId}")
public class DeleteCenterEndpoint {
    private final DeleteCenterHandler handler;

    public DeleteCenterEndpoint(DeleteCenterHandler handler) {
        this.handler = handler;
    }

    @DeleteMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable UUID centerId) {
        handler.execute(centerId);
        return ResponseEntity.noContent().build();
    }
}
