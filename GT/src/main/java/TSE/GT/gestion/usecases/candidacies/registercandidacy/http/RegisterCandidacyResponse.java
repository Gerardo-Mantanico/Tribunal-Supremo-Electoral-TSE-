package TSE.GT.gestion.usecases.candidacies.registercandidacy.http;

import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.gestion.domain.Candidacy;

import java.time.Instant;
import java.util.UUID;

public record RegisterCandidacyResponse(
        UUID id, UUID electionId, UUID partyId, String candidateCui, String candidateName,
        Position position, String municipalityCode, Candidacy.Status status, UUID photoFileId,
        UUID legalDocFileId, long version, Instant createdAt
) {
    public static RegisterCandidacyResponse from(Candidacy candidacy) {
        return new RegisterCandidacyResponse(
                candidacy.id(), candidacy.electionId(), candidacy.partyId(), candidacy.candidateCui(),
                candidacy.candidateName(), candidacy.position(), candidacy.municipalityCode(),
                candidacy.status(), candidacy.photoFileId(), candidacy.legalDocFileId(),
                candidacy.version(), candidacy.createdAt());
    }
}
