package TSE.GT.gestion.core.moduleapi;

import TSE.GT.gestion.core.moduleapi.Position;

import java.util.List;
import java.util.UUID;

public interface BallotApi {
    List<BallotEntry> ballotFor(UUID electionId, String municipalityCode);

    record BallotEntry(
            UUID candidacyId,
            Position position,
            String municipalityCode,
            String candidateName,
            String partyName,
            String partyAcronym,
            UUID photoFileId
    ) {
    }
}
