package TSE.empadronamiento.domain;

import java.time.Instant;
import java.util.UUID;

/** Inscripción de un ciudadano en el padrón de una elección. */
public record VoterRegistration(UUID id, UUID electionId, Cui citizen, Seat seat, boolean enabledAtRegistration,
                                Instant registeredAt) {
    /** El padrón comparte identificador con la SAGA que lo produjo, y con ella el lugar reservado. */
    public static VoterRegistration from(RegistrationSaga saga, Instant now) {
        return new VoterRegistration(saga.id(), saga.electionId(), saga.citizen(), saga.requireSeat(), true, now);
    }
}
