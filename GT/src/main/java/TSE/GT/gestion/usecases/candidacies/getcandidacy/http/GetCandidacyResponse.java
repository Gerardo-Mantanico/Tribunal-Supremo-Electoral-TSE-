package TSE.GT.gestion.usecases.candidacies.getcandidacy.http;

import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.gestion.domain.Candidacy;
import TSE.GT.gestion.domain.CandidacyReview;
import TSE.GT.gestion.usecases.candidacies.getcandidacy.core.GetCandidacyHandler.CandidacyDetail;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record GetCandidacyResponse(CandidacyData candidacy, List<CandidacyReviewEntry> history) {
    public static GetCandidacyResponse from(CandidacyDetail detail) {
        return new GetCandidacyResponse(CandidacyData.from(detail.candidacy()),
                detail.history().stream().map(CandidacyReviewEntry::from).toList());
    }

    public record CandidacyData(
            UUID id, UUID electionId, UUID partyId, String candidateCui, String candidateName,
            Position position, String municipalityCode, Candidacy.Status status, UUID photoFileId,
            UUID legalDocFileId, long version, Instant createdAt
    ) {
        static CandidacyData from(Candidacy candidacy) {
            return new CandidacyData(
                    candidacy.id(), candidacy.electionId(), candidacy.partyId(), candidacy.candidateCui(),
                    candidacy.candidateName(), candidacy.position(), candidacy.municipalityCode(),
                    candidacy.status(), candidacy.photoFileId(), candidacy.legalDocFileId(),
                    candidacy.version(), candidacy.createdAt());
        }
    }

    public record CandidacyReviewEntry(
            UUID id, UUID candidacyId, Candidacy.Status fromStatus, Candidacy.Status toStatus,
            String reason, String actor, Instant at
    ) {
        static CandidacyReviewEntry from(CandidacyReview review) {
            return new CandidacyReviewEntry(
                    review.id(), review.candidacyId(), review.fromStatus(), review.toStatus(),
                    review.reason(), review.actor(), review.at());
        }
    }
}
