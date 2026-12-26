package TSE.votacion.voting;

import TSE.votacion.replica.core.moduleapi.Position;
import TSE.votacion.voting.core.moduleapi.VotingQueryApi;
import TSE.votacion.voting.domain.Ballot;
import TSE.votacion.voting.domain.BallotRepository;
import TSE.votacion.voting.domain.ParticipationRepository;
import TSE.votacion.voting.domain.Selection;
import TSE.votacion.voting.infrastructure.VotingQueryApiImpl;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class VotingQueryApiImplTest {
    @Test
    void publishesBallotsAsIdentityFreeSnapshots() {
        UUID electionId = UUID.randomUUID();
        UUID candidacyId = UUID.randomUUID();
        BallotRepository ballots = mock(BallotRepository.class);
        ParticipationRepository participations = mock(ParticipationRepository.class);
        when(ballots.findByElection(electionId)).thenReturn(List.of(
                new Ballot(UUID.randomUUID(), electionId, "0101", List.of(
                        new Selection(Position.PRESIDENCIA, candidacyId, false),
                        new Selection(Position.ALCALDIA, null, true)))));

        VotingQueryApi api = new VotingQueryApiImpl(participations, ballots);

        assertEquals(List.of(new VotingQueryApi.AcceptedBallot("0101", List.of(
                        new VotingQueryApi.SelectionSnapshot(Position.PRESIDENCIA, candidacyId, false),
                        new VotingQueryApi.SelectionSnapshot(Position.ALCALDIA, null, true)))),
                api.acceptedBallotsForElection(electionId));
        assertFalse(Arrays.stream(Ballot.class.getRecordComponents())
                .anyMatch(component -> component.getName().equals("citizenCui")));
        assertFalse(Arrays.stream(VotingQueryApi.AcceptedBallot.class.getRecordComponents())
                .anyMatch(component -> component.getName().equals("citizenCui")));
    }
}
