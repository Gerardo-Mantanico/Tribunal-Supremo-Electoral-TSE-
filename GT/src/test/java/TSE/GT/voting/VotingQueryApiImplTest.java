package TSE.GT.voting;

import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.voting.core.moduleapi.VotingQueryApi;
import TSE.GT.voting.domain.Ballot;
import TSE.GT.voting.domain.BallotRepository;
import TSE.GT.voting.domain.ParticipationRepository;
import TSE.GT.voting.domain.Selection;
import TSE.GT.voting.infrastructure.VotingQueryApiImpl;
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
