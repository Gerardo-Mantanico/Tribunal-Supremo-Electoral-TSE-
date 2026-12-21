package TSE.GT.electorado.usecases.territory.synccatalogs.http;

import TSE.GT.electorado.usecases.territory.synccatalogs.core.SyncTerritoryCatalogsHandler;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/territories/sync")
public class SyncTerritoryCatalogsEndpoint {
    private final SyncTerritoryCatalogsHandler handler;

    public SyncTerritoryCatalogsEndpoint(SyncTerritoryCatalogsHandler handler) {
        this.handler = handler;
    }

    /** Fuerza la importación de departamentos y municipios desde RENAP. */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public SyncTerritoryCatalogsHandler.SyncResult sync() {
        return handler.execute();
    }
}
