package TSE.GT.gestion.usecases.venues.managecenters.http;

import TSE.GT.gestion.usecases.venues.managecenters.core.CreateCenterCommand;
import TSE.GT.gestion.usecases.venues.managecenters.core.UpdateCenterHandler;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/centers/{centerId}")
public class UpdateCenterEndpoint {
    private final UpdateCenterHandler handler;

    public UpdateCenterEndpoint(UpdateCenterHandler handler) {
        this.handler = handler;
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public UpdateCenterResponse update(@PathVariable UUID centerId, @Valid @RequestBody UpdateCenterRequest request) {
        return UpdateCenterResponse.from(handler.execute(centerId, new CreateCenterCommand(request.code(),
                request.name(), request.address(), request.departmentCode(), request.municipalityCode())));
    }
}
