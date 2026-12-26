package TSE.votacion.replica.core.moduleapi;

import java.util.List;
import java.util.UUID;

public interface BallotApi {
    /** Candidaturas que ve un elector del municipio: las nacionales y las de su alcaldía. */
    List<BallotEntry> ballotFor(UUID electionId, String municipalityCode);

    /** Todas las candidaturas de la elección, para el escrutinio. */
    List<BallotEntry> allEntries(UUID electionId);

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
