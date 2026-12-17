package TSE.GT.registration.api;

import java.util.UUID;

public interface RegistrationQueryApi {
    Assignment findAssignment(String cui, UUID electionId);

    record Assignment(UUID tableId, UUID centerId, String municipalityCode) {
    }
}
