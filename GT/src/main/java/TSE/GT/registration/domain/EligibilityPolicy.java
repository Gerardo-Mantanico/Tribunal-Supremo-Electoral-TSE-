package TSE.GT.registration.domain;

import java.time.LocalDate;

public interface EligibilityPolicy {
    void check(LocalDate birthDate, boolean enabled, LocalDate electionDate);
}
