package TSE.votacion.replica.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Empadronado, con lo mínimo para votar: sin nombre ni correo. */
public record Voter(UUID electionId, String citizenCui, UUID tableId, UUID centerId, String departmentCode,
                    String municipalityCode, Instant registeredAt) {
    public Voter {
        Objects.requireNonNull(electionId, "electionId");
        Objects.requireNonNull(tableId, "tableId");
        Objects.requireNonNull(centerId, "centerId");
        Objects.requireNonNull(registeredAt, "registeredAt");
        if (citizenCui == null || !citizenCui.matches("\\d{13}")) {
            throw new IllegalArgumentException("A voter requires a 13-digit CUI");
        }
        if (departmentCode == null || departmentCode.isBlank()
                || municipalityCode == null || municipalityCode.isBlank()) {
            throw new IllegalArgumentException("A voter requires a department and a municipality");
        }
    }
}
