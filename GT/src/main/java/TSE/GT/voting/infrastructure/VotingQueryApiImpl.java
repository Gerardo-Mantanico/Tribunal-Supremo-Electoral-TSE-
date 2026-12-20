package TSE.GT.voting.infrastructure;

import TSE.GT.voting.core.moduleapi.BallotCountApi;
import TSE.GT.voting.core.moduleapi.VotingQueryApi;
import TSE.GT.voting.domain.BallotRepository;
import TSE.GT.voting.domain.ParticipationRepository;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;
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
    public Map<String, Long> acceptedBallotsByMunicipality(UUID electionId) { return ballots.countByMunicipality(electionId); }
    public List<VotingQueryApi.AcceptedBallot> acceptedBallotsForElection(UUID electionId) {
        return ballots.findByElection(electionId).stream()
                .map(ballot -> new VotingQueryApi.AcceptedBallot(ballot.municipalityCode(),
                        ballot.selections().stream()
                                .map(selection -> new VotingQueryApi.SelectionSnapshot(selection.position(),
                                        selection.candidacyId(), selection.blank()))
                                .toList()))
                .toList();
    }
}
