package TSE.GT.electorado.core.port.out;

import TSE.GT.electorado.domain.Department;
import TSE.GT.electorado.domain.Municipality;

import java.util.List;
import java.util.Optional;

/** Fuente oficial de los catálogos territoriales (API RENAP). */
public interface TerritoryCatalogSource {
    List<Department> departments();

    List<Municipality> municipalities();

    Optional<Municipality> municipality(String code);

    Optional<Department> department(String code);
}
