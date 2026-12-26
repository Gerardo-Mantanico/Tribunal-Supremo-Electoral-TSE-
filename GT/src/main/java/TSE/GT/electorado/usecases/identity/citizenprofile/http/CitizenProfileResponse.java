package TSE.GT.electorado.usecases.identity.citizenprofile.http;

import java.time.LocalDate;

public record CitizenProfileResponse(String cui, LocalDate birthDate, boolean enabled, String departmentCode,
                                     String municipalityCode, String email) {
}
