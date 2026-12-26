package TSE.GT.electorado.usecases.identity.citizenprofile.core;

import java.time.LocalDate;

public record CitizenProfile(String cui, LocalDate birthDate, boolean enabled, String departmentCode,
                             String municipalityCode, String email) {
}
