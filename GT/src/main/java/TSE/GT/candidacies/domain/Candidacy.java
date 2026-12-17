package TSE.GT.candidacies.domain;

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
    }
}
