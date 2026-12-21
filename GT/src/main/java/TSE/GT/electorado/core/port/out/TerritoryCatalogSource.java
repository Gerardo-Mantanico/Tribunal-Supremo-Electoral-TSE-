package TSE.GT.electorado.core.port.out;

import TSE.GT.electorado.domain.Department;
import TSE.GT.electorado.domain.Municipality;

import java.util.List;

/** Fuente oficial de los catálogos territoriales (API RENAP). */
public interface TerritoryCatalogSource {
    List<Department> departments();

    List<Municipality> municipalities();
}
