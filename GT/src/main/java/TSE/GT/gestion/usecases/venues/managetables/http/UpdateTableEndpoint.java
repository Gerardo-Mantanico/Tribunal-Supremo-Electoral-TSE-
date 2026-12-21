package TSE.GT.gestion.usecases.venues.managetables.http;

import TSE.GT.gestion.usecases.venues.managetables.core.CreateTableCommand;
import TSE.GT.gestion.usecases.venues.managetables.core.UpdateTableHandler;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/tables/{tableId}")
public class UpdateTableEndpoint {
    private final UpdateTableHandler handler;

    public UpdateTableEndpoint(UpdateTableHandler handler) {
        this.handler = handler;
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public UpdateTableResponse update(@PathVariable UUID tableId, @Valid @RequestBody UpdateTableRequest request) {
        return UpdateTableResponse.from(
                handler.execute(tableId, new CreateTableCommand(request.code(), request.capacity())));
    }
}
