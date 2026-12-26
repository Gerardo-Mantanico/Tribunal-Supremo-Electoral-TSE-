package TSE.votacion.voting.usecases.getballot.core;

import TSE.votacion.replica.core.moduleapi.BallotApi;

import java.util.List;
import java.util.UUID;

public record GetBallotResult(UUID electionId, String municipalityCode, List<BallotApi.BallotEntry> entries) {
    public GetBallotResult {
        entries = List.copyOf(entries);
    }
}
