package TSE.GT.domain;

import TSE.GT.electorado.domain.CitizenEligibilityPolicy;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CitizenEligibilityPolicyTest {
    private final CitizenEligibilityPolicy policy = new CitizenEligibilityPolicy();
    private final LocalDate electionDate = LocalDate.of(2026, 11, 15);

    @Test
    void acceptsCitizenWhoTurnsEighteenOnElectionDay() {
        assertDoesNotThrow(() -> policy.check(LocalDate.of(2008, 11, 15), true, electionDate));
    }

    @Test
    void rejectsDisabledCitizenMissingBirthDateAndUnderageCitizen() {
        assertThrows(IllegalArgumentException.class,
                () -> policy.check(LocalDate.of(2000, 1, 1), false, electionDate));
        assertThrows(IllegalArgumentException.class,
                () -> policy.check(null, true, electionDate));
        assertThrows(IllegalArgumentException.class,
                () -> policy.check(LocalDate.of(2008, 11, 16), true, electionDate));
    }
}
