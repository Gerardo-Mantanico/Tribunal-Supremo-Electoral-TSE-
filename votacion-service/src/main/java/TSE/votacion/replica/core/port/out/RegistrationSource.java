package TSE.votacion.replica.core.port.out;

import TSE.votacion.replica.domain.Voter;

import java.util.Optional;
import java.util.UUID;

/** Padrón original, propiedad de empadronamiento. Vacío si el ciudadano no está empadronado. */
public interface RegistrationSource {
    Optional<Voter> find(UUID electionId, String citizenCui);
}
