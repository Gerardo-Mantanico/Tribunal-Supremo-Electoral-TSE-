package TSE.GT.gestion.usecases.candidacies.listpubliccandidacies.http;

import TSE.GT.gestion.core.moduleapi.CandidacySummary;
import TSE.GT.gestion.core.moduleapi.Position;

import java.util.UUID;

/** Datos públicos de una candidatura aprobada: sin CUI ni documento legal (§1). */
public record PublicCandidacyResponse(
        UUID id, UUID electionId, UUID partyId, String candidateName, Position position,
        String municipalityCode, UUID photoFileId
) {
    public static PublicCandidacyResponse from(CandidacySummary candidacy) {
        return new PublicCandidacyResponse(
                candidacy.id(), candidacy.electionId(), candidacy.partyId(), candidacy.candidateName(),
                candidacy.position(), candidacy.municipalityCode(), candidacy.photoFileId());
    }
}
