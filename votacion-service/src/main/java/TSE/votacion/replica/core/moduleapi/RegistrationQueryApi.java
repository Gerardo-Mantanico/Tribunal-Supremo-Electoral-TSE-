package TSE.votacion.replica.core.moduleapi;

import java.util.Map;
import java.util.UUID;

public interface RegistrationQueryApi {
    /**
     * Mesa asignada al ciudadano. Si aún no está en la copia local la pide a empadronamiento, así que no debe
     * llamarse con una transacción o un bloqueo abiertos.
     */
    Assignment findAssignment(String cui, UUID electionId);

    long countRegistered(UUID electionId);

    Map<String, Long> registeredByDepartment(UUID electionId);

    Map<String, Long> registeredByMunicipality(UUID electionId);

    record Assignment(UUID tableId, UUID centerId, String municipalityCode) {
    }
}
