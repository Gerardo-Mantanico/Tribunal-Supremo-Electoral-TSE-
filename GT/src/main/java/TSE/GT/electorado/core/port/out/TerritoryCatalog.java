package TSE.GT.electorado.core.port.out;

import TSE.GT.electorado.domain.Municipality;

import java.util.Optional;

public interface TerritoryCatalog {
    Optional<Municipality> findMunicipality(String code);

    boolean municipalityBelongsToDepartment(String municipalityCode, String departmentCode);
}
