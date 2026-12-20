package TSE.GT.electorado.core.moduleapi;

import java.util.Map;
import java.util.UUID;

public interface RegistrationQueryApi {
    Assignment findAssignment(String cui, UUID electionId);

    long countRegistered(UUID electionId);

    Map<String, Long> registeredByDepartment(UUID electionId);

    Map<String, Long> registeredByMunicipality(UUID electionId);

    record Assignment(UUID tableId, UUID centerId, String municipalityCode) {
    }
}
