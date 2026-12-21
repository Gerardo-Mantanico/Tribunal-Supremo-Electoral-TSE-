package TSE.GT.electorado.core.port.out;

import TSE.GT.electorado.domain.Department;
import TSE.GT.electorado.domain.Municipality;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface TerritoryCatalog {
    Optional<Municipality> findMunicipality(String code);

    boolean municipalityBelongsToDepartment(String municipalityCode, String departmentCode);

    /** Inserta o actualiza por código (sin duplicados) y marca la fecha de sincronización. */
    void upsertAll(List<Department> departments, List<Municipality> municipalities, Instant syncedAt);

    List<Department> departments();

    List<Municipality> municipalities(String departmentCode);
}
