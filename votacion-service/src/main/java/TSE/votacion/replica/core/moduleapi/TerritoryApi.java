package TSE.votacion.replica.core.moduleapi;

import java.util.Map;
import java.util.UUID;

public interface TerritoryApi {
    /** Departamento de cada municipio que participa en la elección. */
    Map<String, String> departmentByMunicipality(UUID electionId);
}
