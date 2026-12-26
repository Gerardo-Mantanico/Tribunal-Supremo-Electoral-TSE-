package TSE.empadronamiento.core.event;

import TSE.empadronamiento.domain.RegistrationElection;
import TSE.empadronamiento.domain.VoterRegistration;
import TSE.empadronamiento.platform.messaging.EventType;

import java.time.Instant;
import java.util.UUID;

/** EmpadronamientoConfirmado: lo usan notificaciones (aviso) y votación (copia local del padrón). */
public record RegistrationConfirmed(UUID registrationId, UUID electionId, String electionName, String citizenCui,
                                    String email, UUID tableId, String tableCode, UUID centerId, String centerCode,
                                    String departmentCode, String municipalityCode, Instant registeredAt) {
    public static final EventType TYPE =
            new EventType("EmpadronamientoConfirmado", 1, "empadronamiento.confirmado");

    public static RegistrationConfirmed of(VoterRegistration registration, RegistrationElection election,
                                           String email) {
        return new RegistrationConfirmed(registration.id(), registration.electionId(), election.name(),
                registration.citizen().value(), email, registration.seat().tableId(), registration.seat().tableCode(),
                registration.seat().centerId(), registration.seat().centerCode(),
                registration.seat().departmentCode(), registration.seat().municipality().value(),
                registration.registeredAt());
    }
}
