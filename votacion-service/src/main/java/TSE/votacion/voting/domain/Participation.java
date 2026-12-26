package TSE.votacion.voting.domain;

import java.time.LocalDate;
import java.util.UUID;

public record Participation(UUID electionId, String citizenCui, UUID tableId, LocalDate votedOn) {
}
