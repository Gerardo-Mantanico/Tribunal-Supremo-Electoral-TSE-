package TSE.GT.electorado.usecases.territory.synccatalogs.core;

import TSE.GT.electorado.core.port.out.TerritoryCatalog;
import TSE.GT.electorado.core.port.out.TerritoryCatalogSource;
import TSE.GT.electorado.domain.Department;
import TSE.GT.electorado.domain.Municipality;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * §7: importa los catálogos de departamentos y municipios desde la API RENAP a las tablas
 * {@code renap.department} y {@code renap.municipality}.
 * <ul>
 *   <li>Primero descarga ambos catálogos; si RENAP falla no se escribe nada.</li>
 *   <li>Valida que cada municipio pertenezca a un departamento del catálogo.</li>
 *   <li>Guarda con upsert por código en una sola transacción: no hay duplicados ni cargas parciales.</li>
 * </ul>
 */
@Service
public class SyncTerritoryCatalogsHandler {
    private static final Logger log = LoggerFactory.getLogger(SyncTerritoryCatalogsHandler.class);
    private final TerritoryCatalogSource source;
    private final TerritoryCatalog catalog;
    private final Clock clock;

    public SyncTerritoryCatalogsHandler(TerritoryCatalogSource source, TerritoryCatalog catalog, Clock clock) {
        this.source = source;
        this.catalog = catalog;
        this.clock = clock;
    }

    @Transactional
    public SyncResult execute() {
        List<Department> departments = source.departments();
        List<Municipality> municipalities = source.municipalities();

        Set<String> departmentCodes = departments.stream().map(Department::code).collect(Collectors.toSet());
        List<String> orphans = municipalities.stream()
                .filter(m -> !departmentCodes.contains(m.departmentCode()))
                .map(Municipality::code)
                .toList();
        if (!orphans.isEmpty()) {
            throw new IllegalStateException("RENAP returned municipalities without a known department: " + orphans);
        }

        Instant now = clock.instant();
        catalog.upsertAll(departments, municipalities, now);
        log.info("RENAP territorial catalogs synchronized: {} departments, {} municipalities",
                departments.size(), municipalities.size());
        return new SyncResult(departments.size(), municipalities.size(), now);
    }

    public record SyncResult(int departments, int municipalities, Instant syncedAt) {
    }
}
