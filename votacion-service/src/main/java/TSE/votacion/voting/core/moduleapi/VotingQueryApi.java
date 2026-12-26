package TSE.votacion.voting.core.moduleapi;

import TSE.votacion.replica.core.moduleapi.Position;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface VotingQueryApi {
    long countParticipation(UUID electionId);

    Map<String, Long> acceptedBallotsByMunicipality(UUID electionId);

    List<AcceptedBallot> acceptedBallotsForElection(UUID electionId);

    record AcceptedBallot(String municipalityCode, List<SelectionSnapshot> selections) {
        public AcceptedBallot {
            selections = List.copyOf(selections);
        }
    }

    record SelectionSnapshot(Position position, UUID candidacyId, boolean blank) {
    }
}
