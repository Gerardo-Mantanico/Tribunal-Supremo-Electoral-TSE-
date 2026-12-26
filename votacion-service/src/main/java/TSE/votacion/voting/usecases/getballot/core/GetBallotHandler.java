package TSE.votacion.voting.usecases.getballot.core;

import TSE.votacion.replica.core.moduleapi.RegistrationQueryApi;
import TSE.votacion.replica.core.moduleapi.BallotApi;
import TSE.votacion.replica.core.moduleapi.ElectionQueryApi;
import TSE.votacion.replica.core.moduleapi.ElectionSnapshot;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

@Service
public class GetBallotHandler {
    private final ElectionQueryApi elections;
    private final RegistrationQueryApi registrations;
    private final BallotApi ballotApi;
    private final Clock clock;

    public GetBallotHandler(ElectionQueryApi elections, RegistrationQueryApi registrations,
                            BallotApi ballotApi, Clock clock) {
        this.elections = elections;
        this.registrations = registrations;
        this.ballotApi = ballotApi;
        this.clock = clock;
    }

    public GetBallotResult execute(UUID electionId, String citizenCui) {
        ElectionSnapshot election = elections.requireById(electionId);
        if (!election.acceptsVotes(clock.instant())) {
            throw new IllegalStateException("The election is not open for voting");
        }
        RegistrationQueryApi.Assignment assignment = registrations.findAssignment(citizenCui, electionId);
        List<BallotApi.BallotEntry> entries = ballotApi.ballotFor(electionId, assignment.municipalityCode());
        return new GetBallotResult(electionId, assignment.municipalityCode(), entries);
    }
}
