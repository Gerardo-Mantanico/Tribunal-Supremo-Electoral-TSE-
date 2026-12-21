package TSE.GT.gestion.usecases.candidacies.listcandidacies.http;

import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.gestion.domain.Candidacy;

import java.time.Instant;
import java.util.UUID;

public record ListCandidaciesResponse(
        UUID id, UUID electionId, UUID partyId, String candidateCui, String candidateName,
        Position position, String municipalityCode, Candidacy.Status status, UUID photoFileId,
        UUID legalDocFileId, long version, Instant createdAt
) {
    public static ListCandidaciesResponse from(Candidacy candidacy) {
        return new ListCandidaciesResponse(
                candidacy.id(), candidacy.electionId(), candidacy.partyId(), candidacy.candidateCui(),
                candidacy.candidateName(), candidacy.position(), candidacy.municipalityCode(),
                candidacy.status(), candidacy.photoFileId(), candidacy.legalDocFileId(),
                candidacy.version(), candidacy.createdAt());
    }
}
