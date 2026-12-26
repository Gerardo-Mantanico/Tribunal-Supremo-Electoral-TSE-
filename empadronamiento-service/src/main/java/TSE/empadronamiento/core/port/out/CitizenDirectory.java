package TSE.empadronamiento.core.port.out;

import TSE.empadronamiento.domain.Cui;

import java.time.LocalDate;
import java.util.Optional;

/** Datos del ciudadano validados por RENAP. */
public interface CitizenDirectory {
    /** Vacío si el ciudadano no existe. Lanza ServiceUnavailableException si no se pudo consultar. */
    Optional<Citizen> find(Cui cui);

    record Citizen(LocalDate birthDate, boolean enabled, String municipalityCode, String email) {
    }
}
