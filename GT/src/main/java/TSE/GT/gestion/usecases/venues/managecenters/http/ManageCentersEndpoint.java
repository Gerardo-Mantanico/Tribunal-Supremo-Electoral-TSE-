package TSE.GT.gestion.usecases.venues.managecenters.http;

import TSE.GT.gestion.domain.Center;
import TSE.GT.gestion.usecases.venues.managecenters.core.CreateCenterCommand;
import TSE.GT.gestion.usecases.venues.managecenters.core.DeleteCenterHandler;
import TSE.GT.gestion.usecases.venues.managecenters.core.ListCentersHandler;
import TSE.GT.gestion.usecases.venues.managecenters.core.UpdateCenterHandler;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
public class ManageCentersEndpoint {
    private final UpdateCenterHandler update;
    private final DeleteCenterHandler delete;
    private final ListCentersHandler list;

    public ManageCentersEndpoint(UpdateCenterHandler update, DeleteCenterHandler delete, ListCentersHandler list) {
        this.update = update;
        this.delete = delete;
        this.list = list;
    }

    @GetMapping("/elections/{electionId}/centers")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ListCentersHandler.CenterView> list(@PathVariable UUID electionId,
                                                    @RequestParam(required = false) String department,
                                                    @RequestParam(required = false) String municipality) {
        return list.execute(electionId, department, municipality);
    }

    @PutMapping("/centers/{centerId}")
    @PreAuthorize("hasRole('ADMIN')")
    public Center update(@PathVariable UUID centerId, @Valid @RequestBody CreateCenterRequest request) {
        return update.execute(centerId, new CreateCenterCommand(request.code(), request.name(),
                request.address(), request.departmentCode(), request.municipalityCode()));
    }

    @DeleteMapping("/centers/{centerId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable UUID centerId) {
        delete.execute(centerId);
        return ResponseEntity.noContent().build();
    }
}
