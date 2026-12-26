package TSE.votacion.voting.infrastructure;

import TSE.votacion.voting.core.moduleapi.VotingQueryApi;
import TSE.votacion.voting.domain.BallotRepository;
import TSE.votacion.voting.domain.ParticipationRepository;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class VotingQueryApiImpl implements VotingQueryApi {
    private final ParticipationRepository participations;
    private final BallotRepository ballots;
    public VotingQueryApiImpl(ParticipationRepository participations, BallotRepository ballots) {
        this.participations=participations; this.ballots=ballots;
    }
    public long countParticipation(UUID electionId) { return participations.countByElection(electionId); }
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
