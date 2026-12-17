package TSE.GT.parties.domain;

import java.util.UUID;

public record Party(UUID id, UUID electionId, String name, String acronym, String phone,
                    UUID logoFileId, UUID documentFileId, String representativeCui,
                    PartyStatus status, long version, java.time.Instant createdAt) {
    public Party {
        if (name == null || name.isBlank() || name.trim().length() > 100) throw new IllegalArgumentException("Party name is invalid");
        if (acronym == null || acronym.isBlank() || acronym.trim().length() > 10) throw new IllegalArgumentException("Party acronym is invalid");
        if (phone == null || !phone.matches("[0-9]{8}")) throw new IllegalArgumentException("Party phone is invalid");
        if (logoFileId == null || documentFileId == null || representativeCui == null || representativeCui.isBlank()) throw new IllegalArgumentException("Party documents and representative are required");
    }
    public enum PartyStatus {
        PENDIENTE,
        OBSERVADO,
        RECHAZADO,
        APROBADO
    }
}
