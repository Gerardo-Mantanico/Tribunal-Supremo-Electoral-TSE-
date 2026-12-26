package TSE.votacion.voting;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import TSE.votacion.replica.core.moduleapi.BallotApi;
import TSE.votacion.replica.core.moduleapi.Position;
import TSE.votacion.replica.core.moduleapi.ElectionQueryApi;
import TSE.votacion.replica.core.moduleapi.ElectionState;
import TSE.votacion.replica.core.moduleapi.RegistrationQueryApi;
import TSE.votacion.support.Fixtures;
import TSE.votacion.voting.domain.Ballot;
import TSE.votacion.voting.domain.BallotRepository;
import TSE.votacion.voting.domain.Participation;
import TSE.votacion.voting.domain.ParticipationRepository;
import TSE.votacion.voting.usecases.castvote.core.CastVoteCommand;
import TSE.votacion.voting.usecases.castvote.core.CastVoteHandler;
import org.springframework.transaction.support.TransactionOperations;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CastVoteHandlerTest {
    private static final UUID PRES_ID = UUID.fromString("20000000-0000-0000-0000-000000000001");
    private static final UUID MAYOR_ID = UUID.fromString("30000000-0000-0000-0000-000000000001");
    private static final UUID TABLE_ID = UUID.fromString("50000000-0000-0000-0000-000000000001");

    private final ParticipationRepository participations = mock(ParticipationRepository.class);
    private final BallotRepository ballots = mock(BallotRepository.class);
    private final ElectionQueryApi elections = mock(ElectionQueryApi.class);
    private final RegistrationQueryApi registrations = mock(RegistrationQueryApi.class);
    private final BallotApi ballotApi = mock(BallotApi.class);
    private final CastVoteHandler handler = new CastVoteHandler(participations, ballots, elections,
            registrations, ballotApi, Fixtures.clock("2026-11-15T14:00:00Z"),
            TransactionOperations.withoutTransaction());

    @Test
    void castsBallotAndRegistersParticipation() {
        electionIs(ElectionState.ABIERTA, ElectionState.ABIERTA);
        when(registrations.findAssignment("2000000000021", Fixtures.ELECTION_ID))
                .thenReturn(new RegistrationQueryApi.Assignment(TABLE_ID, UUID.randomUUID(), "0101"));
        when(ballotApi.ballotFor(Fixtures.ELECTION_ID, "0101")).thenReturn(List.of(
                new BallotApi.BallotEntry(PRES_ID, Position.PRESIDENCIA, null, "Candidato", "Partido", "PAD", Fixtures.PHOTO_ID),
                new BallotApi.BallotEntry(MAYOR_ID, Position.ALCALDIA, "0101", "Alcalde", "Partido", "PAD", Fixtures.PHOTO_ID)));

        when(participations.registerOnce(any())).thenReturn(true);
        handler.execute(Fixtures.ELECTION_ID, "2000000000021", new CastVoteCommand(List.of(
                new CastVoteCommand.Selection(Position.PRESIDENCIA, PRES_ID, false),
                new CastVoteCommand.Selection(Position.ALCALDIA, null, true))));

        ArgumentCaptor<Participation> participation = ArgumentCaptor.forClass(Participation.class);
        verify(participations).registerOnce(participation.capture());
        assertEquals("2000000000021", participation.getValue().citizenCui());
        assertEquals(TABLE_ID, participation.getValue().tableId());
        assertEquals(LocalDate.of(2026, 11, 15), participation.getValue().votedOn());

        ArgumentCaptor<Ballot> ballot = ArgumentCaptor.forClass(Ballot.class);
        verify(ballots).save(ballot.capture());
        assertNotNull(ballot.getValue().id());
        assertEquals("0101", ballot.getValue().municipalityCode());
        assertEquals(2, ballot.getValue().selections().size());
        assertFalse(ballot.getValue().selections().get(0).blank());
        assertTrue(ballot.getValue().selections().get(1).blank());
    }

    @Test
    void rejectsClosedOrOutOfWindowElectionsAndDuplicateVotes() {
        electionIs(ElectionState.CERRADA, ElectionState.CERRADA);
        CastVoteCommand request = new CastVoteCommand(List.of(
                new CastVoteCommand.Selection(Position.PRESIDENCIA, PRES_ID, false)));
        assertThrows(IllegalStateException.class, () -> handler.execute(Fixtures.ELECTION_ID, "cui", request));

        electionIs(ElectionState.ABIERTA, ElectionState.ABIERTA);
        CastVoteHandler late = new CastVoteHandler(participations, ballots, elections, registrations, ballotApi,
                Fixtures.clock("2026-11-15T23:00:00Z"), TransactionOperations.withoutTransaction());
        assertThrows(IllegalStateException.class, () -> late.execute(Fixtures.ELECTION_ID, "cui", request));

        when(participations.existsByElectionAndCitizen(Fixtures.ELECTION_ID, "cui")).thenReturn(true);
        assertThrows(IllegalStateException.class, () -> handler.execute(Fixtures.ELECTION_ID, "cui", request));
        verify(participations, never()).registerOnce(any());
        verify(ballots, never()).save(any());
    }

    @Test
    void rejectsInvalidSelections() {
        electionIs(ElectionState.ABIERTA, ElectionState.ABIERTA);
        when(registrations.findAssignment("cui", Fixtures.ELECTION_ID))
                .thenReturn(new RegistrationQueryApi.Assignment(TABLE_ID, UUID.randomUUID(), "0101"));
        when(ballotApi.ballotFor(Fixtures.ELECTION_ID, "0101")).thenReturn(List.of(
                new BallotApi.BallotEntry(PRES_ID, Position.PRESIDENCIA, null, "Candidato", "Partido", "PAD", Fixtures.PHOTO_ID),
                new BallotApi.BallotEntry(MAYOR_ID, Position.ALCALDIA, "0101", "Alcalde", "Partido", "PAD", Fixtures.PHOTO_ID)));

        assertThrows(IllegalArgumentException.class, () -> handler.execute(Fixtures.ELECTION_ID, "cui",
                new CastVoteCommand(List.of(new CastVoteCommand.Selection(Position.PRESIDENCIA, PRES_ID, false)))));

        assertThrows(IllegalArgumentException.class, () -> handler.execute(Fixtures.ELECTION_ID, "cui",
                new CastVoteCommand(List.of(
                        new CastVoteCommand.Selection(Position.PRESIDENCIA, PRES_ID, false),
                        new CastVoteCommand.Selection(Position.PRESIDENCIA, null, true)))));

        assertThrows(IllegalArgumentException.class, () -> handler.execute(Fixtures.ELECTION_ID, "cui",
                new CastVoteCommand(List.of(
                        new CastVoteCommand.Selection(Position.PRESIDENCIA, PRES_ID, true),
                        new CastVoteCommand.Selection(Position.ALCALDIA, MAYOR_ID, false)))));

        assertThrows(IllegalArgumentException.class, () -> handler.execute(Fixtures.ELECTION_ID, "cui",
                new CastVoteCommand(List.of(
                        new CastVoteCommand.Selection(Position.PRESIDENCIA, UUID.randomUUID(), false),
                        new CastVoteCommand.Selection(Position.ALCALDIA, MAYOR_ID, false)))));

        verify(participations, never()).registerOnce(any());
        verify(ballots, never()).save(any());
    }

    @Test
    void rejectsSelectionForMunicipalityOtherThanVoterAssignmentAndMissingPosition() {
        electionIs(ElectionState.ABIERTA, ElectionState.ABIERTA);
        when(registrations.findAssignment("cui", Fixtures.ELECTION_ID))
                .thenReturn(new RegistrationQueryApi.Assignment(TABLE_ID, UUID.randomUUID(), "0101"));
        when(ballotApi.ballotFor(Fixtures.ELECTION_ID, "0101")).thenReturn(List.of(
                new BallotApi.BallotEntry(PRES_ID, Position.PRESIDENCIA, null, "Candidato", "Partido", "PAD", Fixtures.PHOTO_ID),
                new BallotApi.BallotEntry(UUID.randomUUID(), Position.ALCALDIA, "0101", "Alcalde", "Partido", "PAD", Fixtures.PHOTO_ID)));
        assertThrows(IllegalArgumentException.class, () -> handler.execute(Fixtures.ELECTION_ID, "cui",
                new CastVoteCommand(List.of(
                        new CastVoteCommand.Selection(Position.PRESIDENCIA, PRES_ID, false),
                        new CastVoteCommand.Selection(Position.ALCALDIA, MAYOR_ID, false)))));

        when(ballotApi.ballotFor(Fixtures.ELECTION_ID, "0101")).thenReturn(List.of(
                new BallotApi.BallotEntry(PRES_ID, Position.PRESIDENCIA, null, "Candidato", "Partido", "PAD", Fixtures.PHOTO_ID)));
        assertThrows(IllegalArgumentException.class, () -> handler.execute(Fixtures.ELECTION_ID, "cui",
                new CastVoteCommand(List.of(
                        new CastVoteCommand.Selection(Position.ALCALDIA, null, true)))));
    }

    @Test
    void electionClosedWhileVotingRejectsTheVote() {
        electionIs(ElectionState.ABIERTA, ElectionState.CERRADA);
        assignedWithPresidentialBallot();

        assertThrows(IllegalStateException.class, () -> handler.execute(Fixtures.ELECTION_ID, "cui", blankVote()));
        verify(participations, never()).registerOnce(any());
        verify(ballots, never()).save(any());
    }

    @Test
    void simultaneousSecondVoteStoresNoBallot() {
        electionIs(ElectionState.ABIERTA, ElectionState.ABIERTA);
        assignedWithPresidentialBallot();
        when(participations.registerOnce(any())).thenReturn(false);

        assertThrows(IllegalStateException.class, () -> handler.execute(Fixtures.ELECTION_ID, "cui", blankVote()));
        verify(ballots, never()).save(any());
    }

    private void electionIs(ElectionState atStart, ElectionState insideTransaction) {
        when(elections.requireById(Fixtures.ELECTION_ID)).thenReturn(Fixtures.electionSnapshot(atStart));
        when(elections.requireHoldingClose(Fixtures.ELECTION_ID))
                .thenReturn(Fixtures.electionSnapshot(insideTransaction));
    }

    private void assignedWithPresidentialBallot() {
        when(registrations.findAssignment("cui", Fixtures.ELECTION_ID))
                .thenReturn(new RegistrationQueryApi.Assignment(TABLE_ID, UUID.randomUUID(), "0101"));
        when(ballotApi.ballotFor(Fixtures.ELECTION_ID, "0101")).thenReturn(List.of(
                new BallotApi.BallotEntry(PRES_ID, Position.PRESIDENCIA, null, "Candidato", "Partido", "PAD",
                        Fixtures.PHOTO_ID)));
    }

    private static CastVoteCommand blankVote() {
        return new CastVoteCommand(List.of(new CastVoteCommand.Selection(Position.PRESIDENCIA, null, true)));
    }
}
