package TSE.GT.results;

import org.junit.jupiter.api.Test;
import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.electorado.core.moduleapi.RegistrationQueryApi;
import TSE.GT.results.usecases.participation.core.ParticipationHandler;
import TSE.GT.results.usecases.participation.core.ParticipationResponse;
import TSE.GT.support.Fixtures;
import TSE.GT.gestion.core.moduleapi.VenueSnapshotApi;
import TSE.GT.voting.core.moduleapi.VotingQueryApi;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ParticipationHandlerTest {
    private final ElectionQueryApi elections = mock(ElectionQueryApi.class);
    private final RegistrationQueryApi registrations = mock(RegistrationQueryApi.class);
    private final VotingQueryApi voting = mock(VotingQueryApi.class);
    private final VenueSnapshotApi venues = mock(VenueSnapshotApi.class);
    private final ParticipationHandler handler = new ParticipationHandler(elections, registrations, voting, venues);

    @Test
    void nationWideParticipationUsesTotalRegisteredAndAcceptedBallots() {
        when(elections.requireById(Fixtures.ELECTION_ID)).thenReturn(Fixtures.electionSnapshot(ElectionState.ABIERTA));
        when(registrations.countRegistered(Fixtures.ELECTION_ID)).thenReturn(50L);
        when(voting.acceptedBallotsByMunicipality(Fixtures.ELECTION_ID)).thenReturn(Map.of("0101", 12L, "0201", 3L));

        ParticipationResponse response = handler.execute(Fixtures.ELECTION_ID, null, null);

        assertEquals("NACIONAL", response.level());
        assertNull(response.code());
        assertEquals(50, response.registered());
        assertEquals(15, response.acceptedBallots());
        assertEquals(new BigDecimal("30.00"), response.participationPercentage());
        assertEquals(new BigDecimal("70.00"), response.abstentionPercentage());
    }

    @Test
    void departmentalAndMunicipalScopesAreFilteredByCode() {
        when(elections.requireById(Fixtures.ELECTION_ID)).thenReturn(Fixtures.electionSnapshot(ElectionState.CERRADA));
        when(registrations.registeredByDepartment(Fixtures.ELECTION_ID)).thenReturn(Map.of("01", 21L));
        when(voting.acceptedBallotsByMunicipality(Fixtures.ELECTION_ID)).thenReturn(Map.of("0101", 12L, "0201", 3L));
        when(venues.snapshot(Fixtures.ELECTION_ID)).thenReturn(java.util.List.of(
                new VenueSnapshotApi.VenueTableSnapshot(UUID.randomUUID(), UUID.randomUUID(), "C01", "T01", "01", "0101", 300),
                new VenueSnapshotApi.VenueTableSnapshot(UUID.randomUUID(), UUID.randomUUID(), "C05", "T09", "02", "0201", 300)));

        ParticipationResponse department = handler.execute(Fixtures.ELECTION_ID, " departamental ", " 01 ");
        assertEquals("DEPARTAMENTAL", department.level());
        assertEquals("01", department.code());
        assertEquals(21, department.registered());
        assertEquals(12, department.acceptedBallots());
        assertEquals(new BigDecimal("57.14"), department.participationPercentage());
        assertEquals(new BigDecimal("42.86"), department.abstentionPercentage());

        when(registrations.registeredByMunicipality(Fixtures.ELECTION_ID)).thenReturn(Map.of("0101", 12L));
        ParticipationResponse municipality = handler.execute(Fixtures.ELECTION_ID, "MUNICIPAL", "0101");
        assertEquals("MUNICIPAL", municipality.level());
        assertEquals(new BigDecimal("100.00"), municipality.participationPercentage());
        assertEquals(new BigDecimal("0.00"), municipality.abstentionPercentage());
    }

    @Test
    void zeroRegisteredPopulationProducesZeroPercentages() {
        when(elections.requireById(Fixtures.ELECTION_ID)).thenReturn(Fixtures.electionSnapshot(ElectionState.PUBLICADA));
        when(registrations.countRegistered(Fixtures.ELECTION_ID)).thenReturn(0L);
        when(voting.acceptedBallotsByMunicipality(Fixtures.ELECTION_ID)).thenReturn(Map.of());

        ParticipationResponse response = handler.execute(Fixtures.ELECTION_ID, "NACIONAL", null);

        assertEquals(new BigDecimal("0.00"), response.participationPercentage());
        assertEquals(new BigDecimal("0.00"), response.abstentionPercentage());
    }

    @Test
    void rejectsHiddenElectionInvalidLevelsAndMissingOrUnexpectedCodes() {
        when(elections.requireById(Fixtures.ELECTION_ID)).thenReturn(Fixtures.electionSnapshot(ElectionState.PROGRAMADA));
        assertThrows(IllegalStateException.class, () -> handler.execute(Fixtures.ELECTION_ID, "NACIONAL", null));

        when(elections.requireById(Fixtures.ELECTION_ID)).thenReturn(Fixtures.electionSnapshot(ElectionState.ABIERTA));
        assertThrows(IllegalArgumentException.class, () -> handler.execute(Fixtures.ELECTION_ID, "REGIONAL", null));
        assertThrows(IllegalArgumentException.class, () -> handler.execute(Fixtures.ELECTION_ID, "NACIONAL", "01"));
        assertThrows(IllegalArgumentException.class, () -> handler.execute(Fixtures.ELECTION_ID, "DEPARTAMENTAL", null));
        assertThrows(IllegalArgumentException.class, () -> handler.execute(Fixtures.ELECTION_ID, "MUNICIPAL", " "));
    }
}
