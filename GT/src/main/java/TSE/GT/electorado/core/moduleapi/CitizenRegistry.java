package TSE.GT.electorado.core.moduleapi;

import java.util.Optional;
import java.time.LocalDate;

public interface CitizenRegistry {
    Optional<Citizen> findByCui(String cui);

    record Citizen(String cui, LocalDate birthDate, boolean enabled) {
    }
}
