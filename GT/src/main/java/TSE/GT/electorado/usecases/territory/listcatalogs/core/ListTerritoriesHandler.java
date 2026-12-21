package TSE.GT.electorado.usecases.territory.listcatalogs.core;

import TSE.GT.electorado.core.port.out.TerritoryCatalog;
import TSE.GT.electorado.domain.Department;
import TSE.GT.electorado.domain.Municipality;
import org.springframework.stereotype.Service;

import java.util.List;

/** Consulta la copia local de los catálogos importados desde RENAP. */
@Service
public class ListTerritoriesHandler {
    private final TerritoryCatalog catalog;

    public ListTerritoriesHandler(TerritoryCatalog catalog) {
        this.catalog = catalog;
    }

    public List<Department> departments() {
        return catalog.departments();
    }

    public List<Municipality> municipalities(String departmentCode) {
        return catalog.municipalities(departmentCode == null || departmentCode.isBlank() ? null : departmentCode.trim());
    }
}
