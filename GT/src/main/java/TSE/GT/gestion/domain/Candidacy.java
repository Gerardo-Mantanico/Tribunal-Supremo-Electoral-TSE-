package TSE.GT.gestion.domain;

import TSE.GT.gestion.core.moduleapi.Position;

import java.util.UUID;
import java.time.Instant;

public record Candidacy(
        UUID id,
        UUID electionId,
        UUID partyId,
        String candidateCui,
        String candidateName,
        Position position,
        String municipalityCode,
        Status status,
        UUID photoFileId,
        UUID legalDocFileId,
        long version,
        Instant createdAt
) {
    public enum Status {
        PENDIENTE,
        OBSERVADO,
        RECHAZADO,
        APROBADO
    }

    public Candidacy {
        if (position == Position.ALCALDIA && municipalityCode == null) {
            throw new IllegalArgumentException("Mayoral candidacies require a municipality");
        }
        if (position == Position.PRESIDENCIA && municipalityCode != null) {
            throw new IllegalArgumentException("Presidential candidacies cannot have a municipality");
        }
        if (candidateCui == null || candidateCui.isBlank() || candidateName == null || candidateName.isBlank()) {
            throw new IllegalArgumentException("Candidate identity is required");
        }
        if (photoFileId == null || legalDocFileId == null) {
            throw new IllegalArgumentException("Candidate files are required");
        }
        if (status == null) {
            throw new IllegalArgumentException("Candidacy status is required");
        }
    }

    public Candidacy review(Status nextStatus, String reason) {
        if (nextStatus == null) {
            throw new IllegalArgumentException("A review status is required");
        }
        if (status == Status.APROBADO || status == Status.RECHAZADO) {
            throw new IllegalStateException("Approved and rejected candidacies are final and cannot be reviewed again");
        }
        if (status != Status.PENDIENTE) {
            throw new IllegalStateException("Only pending candidacies can be reviewed; the representative must correct it first");
        }
        if (nextStatus == Status.PENDIENTE) {
            throw new IllegalArgumentException("A review cannot move a candidacy back to PENDIENTE");
        }
        if ((nextStatus == Status.OBSERVADO || nextStatus == Status.RECHAZADO)
                && (reason == null || reason.trim().isEmpty())) {
            throw new IllegalArgumentException("A reason is required to observe or reject a candidacy");
        }
        return new Candidacy(id, electionId, partyId, candidateCui, candidateName, position,
                municipalityCode, nextStatus, photoFileId, legalDocFileId, version, createdAt);
    }

    /** Corrección y reenvío del representante: solo desde OBSERVADO y vuelve a PENDIENTE (§4, §5). */
    public Candidacy resubmit(String newCandidateCui, String newCandidateName, Position newPosition,
                              String newMunicipalityCode, UUID newPhotoFileId, UUID newLegalDocFileId) {
        if (status != Status.OBSERVADO) {
            throw new IllegalStateException("Only observed candidacies can be corrected and resubmitted");
        }
        return new Candidacy(id, electionId, partyId, newCandidateCui, newCandidateName, newPosition,
                newMunicipalityCode, Status.PENDIENTE, newPhotoFileId, newLegalDocFileId, version, createdAt);
    }
}
