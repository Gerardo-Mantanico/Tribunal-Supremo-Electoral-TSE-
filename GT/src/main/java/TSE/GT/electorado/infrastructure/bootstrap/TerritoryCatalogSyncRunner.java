package TSE.GT.electorado.infrastructure.bootstrap;

import TSE.GT.electorado.usecases.territory.synccatalogs.core.SyncTerritoryCatalogsHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Importa los catálogos de RENAP al arrancar. Si RENAP no está disponible la aplicación arranca
 * igual con la copia local existente; la sincronización puede repetirse con POST /territories/sync.
 */
@Component
@ConditionalOnProperty(name = "renap.catalog.sync-on-startup", havingValue = "true")
public class TerritoryCatalogSyncRunner implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(TerritoryCatalogSyncRunner.class);
    private final SyncTerritoryCatalogsHandler handler;

    public TerritoryCatalogSyncRunner(SyncTerritoryCatalogsHandler handler) {
        this.handler = handler;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            handler.execute();
        } catch (RuntimeException ex) {
            log.warn("RENAP territorial catalogs could not be synchronized at startup; using local copy: {}",
                    ex.getMessage());
        }
    }
}
