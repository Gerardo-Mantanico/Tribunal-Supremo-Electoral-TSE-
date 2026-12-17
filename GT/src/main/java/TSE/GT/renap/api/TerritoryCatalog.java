package TSE.GT.renap.api;

import TSE.GT.renap.domain.Municipality;

import java.util.Optional;

public interface TerritoryCatalog {
    Optional<Municipality> findMunicipality(String code);

    boolean municipalityBelongsToDepartment(String municipalityCode, String departmentCode);
}
