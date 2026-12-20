package TSE.GT.gestion.usecases.elections;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import TSE.GT.gestion.core.moduleapi.CandidacyQueryApi;
import TSE.GT.gestion.domain.Candidacy;
import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.gestion.domain.Election;
import TSE.GT.gestion.domain.ElectionRepository;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.gestion.core.port.out.TallyPort;
import TSE.GT.gestion.usecases.elections.closeelection.core.CloseElectionHandler;
import TSE.GT.gestion.usecases.elections.createelection.core.CreateElectionHandler;
import TSE.GT.gestion.usecases.elections.createelection.core.CreateElectionCommand;
import TSE.GT.gestion.usecases.elections.openelection.core.OpenElectionHandler;
import TSE.GT.gestion.usecases.elections.scheduleelection.core.ScheduleElectionHandler;
import TSE.GT.gestion.usecases.elections.updateelectiondates.core.UpdateElectionDatesHandler;
import TSE.GT.gestion.usecases.elections.updateelectiondates.core.UpdateElectionDatesCommand;
import TSE.GT.electorado.core.moduleapi.RegistrationSetupApi;
import TSE.GT.support.Fixtures;
import TSE.GT.gestion.core.moduleapi.VenueQueryApi;
import TSE.GT.gestion.core.moduleapi.VenueSnapshotApi;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ElectionLifecycleHandlersTest {
    private final ElectionRepository elections = mock(ElectionRepository.class);
    private final CandidacyQueryApi candidacies = mock(CandidacyQueryApi.class);
    private final VenueQueryApi venues = mock(VenueQueryApi.class);
    private final VenueSnapshotApi venueSnapshots = mock(VenueSnapshotApi.class);
    private final RegistrationSetupApi registrationSetup = mock(RegistrationSetupApi.class);
    private final TallyPort tally = mock(TallyPort.class);

    @Test
    void createsElectionInConfigurationState() {
        when(elections.findByCode("E1")).thenReturn(Optional.empty());
        when(elections.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        Instant party = Instant.parse("2026-10-01T23:59:59Z");
        Instant candidacy = Instant.parse("2026-10-15T23:59:59Z");
        Instant registration = Instant.parse("2026-10-31T23:59:59Z");
        Instant start = Instant.parse("2026-11-15T12:00:00Z");
        Instant end = Instant.parse("2026-11-15T22:00:00Z");

        Election response = new CreateElectionHandler(elections).execute(
                new CreateElectionCommand("E1", "Eleccion", party, candidacy, registration, start, end));

        assertEquals("E1", response.code());
        ArgumentCaptor<Election> captor = ArgumentCaptor.forClass(Election.class);
        verify(elections).save(captor.capture());
        assertEquals(ElectionState.CONFIGURACION, captor.getValue().state());

        when(elections.findByCode("E1")).thenReturn(Optional.of(Fixtures.election(ElectionState.CONFIGURACION)));
        assertThrows(IllegalStateException.class, () -> new CreateElectionHandler(elections).execute(
                new CreateElectionCommand("E1", "Eleccion", party, candidacy, registration, start, end)));
    }

    @Test
    void updatesDatesOnlyInConfigurationState() {
        when(elections.findById(Fixtures.ELECTION_ID)).thenReturn(Optional.of(Fixtures.election(ElectionState.CONFIGURACION)));
        when(elections.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        UpdateElectionDatesHandler handler = new UpdateElectionDatesHandler(elections);
        UpdateElectionDatesCommand command = new UpdateElectionDatesCommand(
                Instant.parse("2026-10-02T23:59:59Z"),
                Instant.parse("2026-10-16T23:59:59Z"),
                Instant.parse("2026-11-01T23:59:59Z"),
                Instant.parse("2026-11-16T12:00:00Z"),
                Instant.parse("2026-11-16T22:00:00Z"));
        Election updated = handler.execute(Fixtures.ELECTION_ID, command);
        assertEquals(Instant.parse("2026-11-01T23:59:59Z"), updated.registrationDeadline());

        when(elections.findById(Fixtures.ELECTION_ID)).thenReturn(Optional.of(Fixtures.election(ElectionState.PROGRAMADA)));
        assertThrows(IllegalStateException.class, () -> handler.execute(Fixtures.ELECTION_ID, command));
        when(elections.findById(Fixtures.ELECTION_ID)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> handler.execute(Fixtures.ELECTION_ID, command));
    }

    @Test
    void opensOnlyScheduledElectionAfterVotingStart() {
        when(elections.findById(Fixtures.ELECTION_ID)).thenReturn(Optional.of(Fixtures.election(ElectionState.PROGRAMADA)));
        when(elections.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        OpenElectionHandler handler = new OpenElectionHandler(elections, Fixtures.clock("2026-11-15T12:00:00Z"));
        assertEquals(ElectionState.ABIERTA, handler.execute(Fixtures.ELECTION_ID).state());

        OpenElectionHandler early = new OpenElectionHandler(elections, Fixtures.clock("2026-11-15T11:00:00Z"));
        assertThrows(IllegalStateException.class, () -> early.execute(Fixtures.ELECTION_ID));

        OpenElectionHandler wrongState = new OpenElectionHandler(elections, Fixtures.clock("2026-11-15T13:00:00Z"));
        when(elections.findById(Fixtures.ELECTION_ID)).thenReturn(Optional.of(Fixtures.election(ElectionState.ABIERTA)));
        assertThrows(IllegalStateException.class, () -> wrongState.execute(Fixtures.ELECTION_ID));

        when(elections.findById(Fixtures.ELECTION_ID)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> wrongState.execute(Fixtures.ELECTION_ID));
    }

    @Test
    void closesOpenElectionAfterVotingEndAndRunsTally() {
        when(elections.findById(Fixtures.ELECTION_ID)).thenReturn(Optional.of(Fixtures.election(ElectionState.ABIERTA)));
        when(elections.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        Instant closedAt = Instant.parse("2026-11-15T22:00:00Z");

        CloseElectionHandler handler = new CloseElectionHandler(elections, tally, Fixtures.clock(closedAt.toString()));
        assertEquals(ElectionState.CERRADA, handler.execute(Fixtures.ELECTION_ID).state());
        verify(tally).tally(Fixtures.ELECTION_ID, closedAt);

        CloseElectionHandler early = new CloseElectionHandler(elections, tally, Fixtures.clock("2026-11-15T21:59:00Z"));
        assertThrows(IllegalStateException.class, () -> early.execute(Fixtures.ELECTION_ID));

        when(elections.findById(Fixtures.ELECTION_ID)).thenReturn(Optional.of(Fixtures.election(ElectionState.CERRADA)));
        CloseElectionHandler wrongState = new CloseElectionHandler(elections, tally, Fixtures.clock(closedAt.toString()));
        assertThrows(IllegalStateException.class, () -> wrongState.execute(Fixtures.ELECTION_ID));
    }

    @Test
    void schedulesElectionAfterDeadlineWithApprovedCandidaciesAndVenues() {
        when(elections.findById(Fixtures.ELECTION_ID)).thenReturn(Optional.of(Fixtures.election(ElectionState.CONFIGURACION)));
        when(elections.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        Candidacy pres = Fixtures.presidential(UUID.randomUUID(), Fixtures.PARTY_ID.toString(), "Candidato", "2000000000007");
        Candidacy mayor = Fixtures.mayoral(UUID.randomUUID(), Fixtures.PARTY_ID, "0101", "Alcalde", "2000000000010");
        when(candidacies.approvedForElection(Fixtures.ELECTION_ID)).thenReturn(List.of(Fixtures.candidacySummary(pres), Fixtures.candidacySummary(mayor)));
        when(venues.countCenters(Fixtures.ELECTION_ID)).thenReturn(1L);
        when(venues.everyCenterHasTable(Fixtures.ELECTION_ID)).thenReturn(true);
        when(venues.municipalitiesWithCenters(Fixtures.ELECTION_ID)).thenReturn(List.of("0101"));
        when(candidacies.existsApprovedForMunicipality(Fixtures.ELECTION_ID, "0101")).thenReturn(true);
        when(venueSnapshots.snapshot(Fixtures.ELECTION_ID)).thenReturn(List.of(
                new VenueSnapshotApi.VenueTableSnapshot(
                        UUID.fromString("50000000-0000-0000-0000-000000000001"),
                        UUID.fromString("60000000-0000-0000-0000-000000000001"),
                        "C01", "T01", "01", "0101", 300)));

        ScheduleElectionHandler handler = new ScheduleElectionHandler(elections, candidacies, venues,
                venueSnapshots, registrationSetup, Fixtures.clock("2026-10-20T12:00:00Z"));
        assertEquals(ElectionState.PROGRAMADA, handler.execute(Fixtures.ELECTION_ID).state());
        ArgumentCaptor<List<RegistrationSetupApi.TableSlotSnapshot>> slots = ArgumentCaptor.captor();
        verify(registrationSetup).initialize(eq(Fixtures.ELECTION_ID), slots.capture());
        assertEquals(1, slots.getValue().size());
    }

    @Test
    void scheduleRejectsWrongStateEarlyDeadlineAndMissingRequirements() {
        when(elections.findById(Fixtures.ELECTION_ID)).thenReturn(Optional.of(Fixtures.election(ElectionState.PROGRAMADA)));
        ScheduleElectionHandler handler = new ScheduleElectionHandler(elections, candidacies, venues,
                venueSnapshots, registrationSetup, Fixtures.clock("2026-10-20T12:00:00Z"));
        assertThrows(IllegalStateException.class, () -> handler.execute(Fixtures.ELECTION_ID));

        when(elections.findById(Fixtures.ELECTION_ID)).thenReturn(Optional.of(Fixtures.election(ElectionState.CONFIGURACION)));
        ScheduleElectionHandler beforeDeadline = new ScheduleElectionHandler(elections, candidacies, venues,
                venueSnapshots, registrationSetup, Fixtures.clock("2026-10-10T12:00:00Z"));
        assertThrows(IllegalStateException.class, () -> beforeDeadline.execute(Fixtures.ELECTION_ID));

        ScheduleElectionHandler afterDeadline = new ScheduleElectionHandler(elections, candidacies, venues,
                venueSnapshots, registrationSetup, Fixtures.clock("2026-10-20T12:00:00Z"));
        when(candidacies.approvedForElection(Fixtures.ELECTION_ID)).thenReturn(List.of());
        assertThrows(IllegalStateException.class, () -> afterDeadline.execute(Fixtures.ELECTION_ID));

        Candidacy mayor = Fixtures.mayoral(UUID.randomUUID(), Fixtures.PARTY_ID, "0101", "Alcalde", "2000000000010");
        when(candidacies.approvedForElection(Fixtures.ELECTION_ID)).thenReturn(List.of(Fixtures.candidacySummary(mayor)));
        assertThrows(IllegalStateException.class, () -> afterDeadline.execute(Fixtures.ELECTION_ID));

        Candidacy pres = Fixtures.presidential(UUID.randomUUID(), Fixtures.PARTY_ID.toString(), "Candidato", "2000000000007");
        when(candidacies.approvedForElection(Fixtures.ELECTION_ID)).thenReturn(List.of(Fixtures.candidacySummary(pres)));
        when(venues.countCenters(Fixtures.ELECTION_ID)).thenReturn(0L);
        assertThrows(IllegalStateException.class, () -> afterDeadline.execute(Fixtures.ELECTION_ID));

        when(venues.countCenters(Fixtures.ELECTION_ID)).thenReturn(1L);
        when(venues.everyCenterHasTable(Fixtures.ELECTION_ID)).thenReturn(false);
        assertThrows(IllegalStateException.class, () -> afterDeadline.execute(Fixtures.ELECTION_ID));

        when(venues.everyCenterHasTable(Fixtures.ELECTION_ID)).thenReturn(true);
        when(venues.municipalitiesWithCenters(Fixtures.ELECTION_ID)).thenReturn(List.of("0201"));
        when(candidacies.existsApprovedForMunicipality(Fixtures.ELECTION_ID, "0201")).thenReturn(false);
        assertThrows(IllegalStateException.class, () -> afterDeadline.execute(Fixtures.ELECTION_ID));

        when(candidacies.existsApprovedForMunicipality(Fixtures.ELECTION_ID, "0201")).thenReturn(true);
        when(venueSnapshots.snapshot(Fixtures.ELECTION_ID)).thenReturn(List.of(
                new VenueSnapshotApi.VenueTableSnapshot(
                        UUID.fromString("50000000-0000-0000-0000-000000000001"),
                        UUID.fromString("60000000-0000-0000-0000-000000000001"),
                        "C01", "T01", "02", "0201", 300)));
        when(elections.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        assertEquals(ElectionState.PROGRAMADA, afterDeadline.execute(Fixtures.ELECTION_ID).state());

        when(elections.findById(Fixtures.ELECTION_ID)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> afterDeadline.execute(Fixtures.ELECTION_ID));
    }

    @Test
    void tallyIsNotCalledWhenElectionCloseFailsEarly() {
        when(elections.findById(Fixtures.ELECTION_ID)).thenReturn(Optional.of(Fixtures.election(ElectionState.ABIERTA)));
        CloseElectionHandler handler = new CloseElectionHandler(elections, tally, Fixtures.clock("2026-11-15T20:00:00Z"));
        assertThrows(IllegalStateException.class, () -> handler.execute(Fixtures.ELECTION_ID));
        verify(tally, never()).tally(any(), any());
        verify(elections, never()).save(any());
    }

    @Test
    void positionEnumAndStateCoverageHelpers() {
        assertEquals(Position.PRESIDENCIA, Position.valueOf("PRESIDENCIA"));
        assertEquals(ElectionState.PUBLICADA, ElectionState.valueOf("PUBLICADA"));
        assertNotEquals(ElectionState.ABIERTA, ElectionState.CERRADA);
    }
}
