package TSE.GT.voting.infrastructure;

import TSE.GT.voting.api.BallotCountApi;
import TSE.GT.voting.api.VotingQueryApi;
import TSE.GT.voting.domain.BallotRepository;
import TSE.GT.voting.domain.ParticipationRepository;
import org.springframework.stereotype.Component;
import java.util.UUID;

@Component
public class VotingQueryApiImpl implements VotingQueryApi, BallotCountApi {
    private final ParticipationRepository participations;
    private final BallotRepository ballots;
    public VotingQueryApiImpl(ParticipationRepository participations, BallotRepository ballots) {
        this.participations=participations; this.ballots=ballots;
    }
    public long countParticipation(UUID electionId) { return participations.countByElection(electionId); }
    public long countAcceptedBallots(UUID electionId) { return ballots.countByElection(electionId); }
}
