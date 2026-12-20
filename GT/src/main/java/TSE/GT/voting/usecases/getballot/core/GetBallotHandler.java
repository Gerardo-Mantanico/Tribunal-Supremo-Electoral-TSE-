package TSE.GT.voting.usecases.getballot.core;

import TSE.GT.electorado.core.moduleapi.RegistrationQueryApi;
import TSE.GT.gestion.core.moduleapi.BallotApi;
import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionSnapshot;
import TSE.GT.gestion.core.moduleapi.ElectionState;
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
        var now = clock.instant();
        if (election.state() != ElectionState.ABIERTA || now.isBefore(election.votingStart())
                || !now.isBefore(election.votingEnd())) {
            throw new IllegalStateException("The election is not open for voting");
        }
        RegistrationQueryApi.Assignment assignment = registrations.findAssignment(citizenCui, electionId);
        List<BallotApi.BallotEntry> entries = ballotApi.ballotFor(electionId, assignment.municipalityCode());
        return new GetBallotResult(electionId, assignment.municipalityCode(), entries);
    }
}
