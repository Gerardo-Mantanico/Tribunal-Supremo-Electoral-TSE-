package TSE.GT.electorado.core.moduleapi;

import java.util.Optional;
import java.time.LocalDate;

public interface CitizenRegistry {
    Optional<Citizen> findByCui(String cui);

    /** Datos de RENAP; departamento y municipio son los de residencia validados (§6). */
    record Citizen(String cui, LocalDate birthDate, boolean enabled, String departmentCode, String municipalityCode) {
        /** Para consultas donde la residencia no es relevante (p. ej. candidatos, §5). */
        public Citizen(String cui, LocalDate birthDate, boolean enabled) {
            this(cui, birthDate, enabled, null, null);
        }
    }
}
