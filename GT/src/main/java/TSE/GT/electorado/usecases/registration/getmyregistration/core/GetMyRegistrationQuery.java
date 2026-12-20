package TSE.GT.electorado.usecases.registration.getmyregistration.core;

import java.util.UUID;

public record GetMyRegistrationQuery(String citizenCui, UUID electionId) {
}
