package TSE.GT.gestion.domain;

import java.util.UUID;

public record Party(UUID id, UUID electionId, String name, String acronym, String phone,
                    UUID logoFileId, UUID documentFileId, String representativeCui,
                    PartyStatus status, long version, java.time.Instant createdAt) {
    public Party {
        if (name == null || name.isBlank() || name.trim().length() > 100) throw new IllegalArgumentException("Party name is invalid");
        if (acronym == null || acronym.isBlank() || acronym.trim().length() > 10) throw new IllegalArgumentException("Party acronym is invalid");
        if (phone == null || !phone.matches("[0-9]{8}")) throw new IllegalArgumentException("Party phone is invalid");
        if (logoFileId == null || documentFileId == null || representativeCui == null || representativeCui.isBlank()) throw new IllegalArgumentException("Party documents and representative are required");
        if (status == null) throw new IllegalArgumentException("Party status is required");
    }

    public Party review(PartyStatus nextStatus, String reason) {
        if (nextStatus == null) {
            throw new IllegalArgumentException("A review status is required");
        }
        if (status == PartyStatus.APROBADO || status == PartyStatus.RECHAZADO) {
            throw new IllegalStateException("Approved and rejected parties are final and cannot be reviewed again");
        }
        if (status != PartyStatus.PENDIENTE) {
            throw new IllegalStateException("Only pending parties can be reviewed; the representative must correct it first");
        }
        if (nextStatus == PartyStatus.PENDIENTE) {
            throw new IllegalArgumentException("A review cannot move a party back to PENDIENTE");
        }
        if ((nextStatus == PartyStatus.OBSERVADO || nextStatus == PartyStatus.RECHAZADO)
                && (reason == null || reason.trim().isEmpty())) {
            throw new IllegalArgumentException("A reason is required to observe or reject a party");
        }
        return new Party(id, electionId, name, acronym, phone, logoFileId, documentFileId,
                representativeCui, nextStatus, version, createdAt);
    }

    /** Corrección y reenvío del representante: solo desde OBSERVADO y vuelve a PENDIENTE (§4). */
    public Party resubmit(String newName, String newAcronym, String newPhone, UUID newLogoFileId, UUID newDocumentFileId) {
        if (status != PartyStatus.OBSERVADO) {
            throw new IllegalStateException("Only observed parties can be corrected and resubmitted");
        }
        return new Party(id, electionId, newName == null ? null : newName.trim(),
                newAcronym == null ? null : newAcronym.trim(), newPhone, newLogoFileId, newDocumentFileId,
                representativeCui, PartyStatus.PENDIENTE, version, createdAt);
    }

    public enum PartyStatus {
        PENDIENTE,
        OBSERVADO,
        RECHAZADO,
        APROBADO
    }
}
