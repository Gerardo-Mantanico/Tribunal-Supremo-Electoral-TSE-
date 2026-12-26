package TSE.empadronamiento.domain;

import java.time.LocalDate;

public final class CitizenEligibilityPolicy implements EligibilityPolicy {
    private static final int MINIMUM_AGE = 18;

    @Override
    public void check(LocalDate birthDate, boolean enabled, LocalDate electionDate) {
        if (!enabled) {
            throw new IllegalArgumentException("Citizen is not enabled");
        }
        if (birthDate == null) {
            throw new IllegalArgumentException("RENAP did not return the birth date");
        }
        if (birthDate.plusYears(MINIMUM_AGE).isAfter(electionDate)) {
            throw new IllegalArgumentException("El ciudadano debe tener al menos 18 años al inicio de la jornada");
        }
    }
}
