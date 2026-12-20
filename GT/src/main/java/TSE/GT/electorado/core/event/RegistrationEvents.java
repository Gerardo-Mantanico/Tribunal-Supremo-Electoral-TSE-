package TSE.GT.electorado.core.event;

import java.util.UUID;

public final class RegistrationEvents {
    private RegistrationEvents() {
    }

    public record VoterRegistered(UUID electionId, String citizenCui, String recipientEmail, String centerName,
                                  String tableCode) {
    }
}
