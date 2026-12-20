package TSE.GT.gestion.domain;

import java.time.LocalDate;

public final class CandidateEligibilityPolicy {
    private static final int MINIMUM_AGE = 18;

    public void check(LocalDate birthDate, boolean enabled, LocalDate electionDate) {
        if (!enabled) {
            throw new IllegalArgumentException("Candidate is not enabled in RENAP");
        }
        if (birthDate == null) {
            throw new IllegalArgumentException("RENAP did not return the candidate birth date");
        }
        if (birthDate.plusYears(MINIMUM_AGE).isAfter(electionDate)) {
            throw new IllegalArgumentException("El candidato debe tener al menos 18 años al inicio de la jornada");
        }
    }
}
