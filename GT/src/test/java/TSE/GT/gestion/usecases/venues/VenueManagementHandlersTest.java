package TSE.GT.gestion.usecases.venues;

import TSE.GT.electorado.core.moduleapi.RegistrationQueryApi;
import TSE.GT.electorado.core.moduleapi.TerritoryQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.gestion.domain.*;
import TSE.GT.gestion.usecases.venues.managecenters.core.CreateCenterCommand;
import TSE.GT.gestion.usecases.venues.managecenters.core.CreateCenterHandler;
import TSE.GT.gestion.usecases.venues.managecenters.core.DeleteCenterHandler;
import TSE.GT.gestion.usecases.venues.managecenters.core.ListCentersHandler;
import TSE.GT.gestion.usecases.venues.managecenters.core.UpdateCenterHandler;
import TSE.GT.gestion.usecases.venues.managetables.core.CreateTableCommand;
import TSE.GT.gestion.usecases.venues.managetables.core.DeleteTableHandler;
import TSE.GT.gestion.usecases.venues.managetables.core.UpdateTableHandler;
import TSE.GT.gestion.usecases.venues.occupancyreport.core.OccupancyReportHandler;
import TSE.GT.gestion.usecases.venues.occupancyreport.core.OccupancyReportQuery;
import TSE.GT.gestion.usecases.venues.occupancyreport.core.OccupancyRow;
import TSE.GT.support.Fixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class VenueManagementHandlersTest {
    private static final UUID ELECTION = Fixtures.ELECTION_ID;
    private final CenterRepository centers = mock(CenterRepository.class);
    private final VotingTableRepository tables = mock(VotingTableRepository.class);
    private final CandidacyRepository candidacies = mock(CandidacyRepository.class);
    private final ElectionQueryApi elections = mock(ElectionQueryApi.class);
    private final RegistrationQueryApi registrations = mock(RegistrationQueryApi.class);
    private final TerritoryQueryApi territories = mock(TerritoryQueryApi.class);
    private final MunicipalityCoveragePolicy coverage = new MunicipalityCoveragePolicy(centers, candidacies);

    private final Center mixco = new Center(UUID.randomUUID(), ELECTION, "C03", "Centro Mixco", "Dir", "01", "0102");
    private final Center guatemala1 = new Center(UUID.randomUUID(), ELECTION, "C01", "Centro 1", "Dir", "01", "0101");
    private final Center guatemala2 = new Center(UUID.randomUUID(), ELECTION, "C02", "Centro 2", "Dir", "01", "0101");

    @BeforeEach
    void configurationElection() {
        when(elections.requireById(ELECTION)).thenReturn(Fixtures.electionSnapshot(ElectionState.CONFIGURACION));
        when(centers.findByElectionId(ELECTION)).thenReturn(List.of(guatemala1, guatemala2, mixco));
        when(centers.findById(mixco.id())).thenReturn(Optional.of(mixco));
        when(centers.findById(guatemala1.id())).thenReturn(Optional.of(guatemala1));
        when(centers.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(tables.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(territories.municipalityBelongsToDepartment(anyString(), anyString())).thenReturn(true);
    }

    @Test
    void rejectsCentersWhoseMunicipalityIsNotInTheRenapDepartment() {
        when(territories.municipalityBelongsToDepartment("0201", "01")).thenReturn(false);
        var command = new CreateCenterCommand("C09", "Centro", "Dir", "01", "0201");

        assertThatThrownBy(() -> new CreateCenterHandler(centers, elections, territories).execute(ELECTION, command))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("RENAP");
        assertThatThrownBy(() -> new UpdateCenterHandler(centers, elections, coverage, territories)
                .execute(mixco.id(), command))
                .isInstanceOf(IllegalArgumentException.class);
        verify(centers, never()).save(any());
    }

    @Test
    void createsACenterWithValidRenapCodes() {
        var command = new CreateCenterCommand(" C09 ", "Centro Nuevo", "Dir", "01", "0101");

        Center created = new CreateCenterHandler(centers, elections, territories).execute(ELECTION, command);

        assertThat(created.code()).isEqualTo("C09");
        assertThat(created.municipalityCode()).isEqualTo("0101");
        verify(territories).municipalityBelongsToDepartment("0101", "01");
    }

    private Candidacy mayoral(String municipality, Candidacy.Status status) {
        return new Candidacy(UUID.randomUUID(), ELECTION, Fixtures.PARTY_ID, "2000000000099", "Alcalde",
                Position.ALCALDIA, municipality, status, Fixtures.PHOTO_ID, Fixtures.LEGAL_ID, 0, Instant.now());
    }

    @Test
    void refusesToDeleteTheLastCenterOfAMunicipalityWithActiveMayoralCandidacies() {
        when(candidacies.findByElection(ELECTION, null, Position.ALCALDIA, "0102"))
                .thenReturn(List.of(mayoral("0102", Candidacy.Status.PENDIENTE)));

        assertThatThrownBy(() -> new DeleteCenterHandler(centers, elections, coverage).execute(mixco.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("0102");
        verify(centers, never()).deleteById(any());
    }

    @Test
    void deletesTheLastCenterWhenTheMunicipalityOnlyHasRejectedCandidacies() {
        when(candidacies.findByElection(ELECTION, null, Position.ALCALDIA, "0102"))
                .thenReturn(List.of(mayoral("0102", Candidacy.Status.RECHAZADO)));

        new DeleteCenterHandler(centers, elections, coverage).execute(mixco.id());

        verify(centers).deleteById(mixco.id());
    }

    @Test
    void deletesACenterWhenAnotherCenterStillCoversTheMunicipality() {
        new DeleteCenterHandler(centers, elections, coverage).execute(guatemala1.id());

        verify(centers).deleteById(guatemala1.id());
        verifyNoInteractions(candidacies);
    }

    @Test
    void refusesToMoveTheLastCenterOutOfAMunicipalityWithActiveMayoralCandidacies() {
        when(candidacies.findByElection(ELECTION, null, Position.ALCALDIA, "0102"))
                .thenReturn(List.of(mayoral("0102", Candidacy.Status.APROBADO)));
        var command = new CreateCenterCommand("C03", "Centro Mixco", "Dir", "01", "0101");

        assertThatThrownBy(() -> new UpdateCenterHandler(centers, elections, coverage, territories).execute(mixco.id(), command))
                .isInstanceOf(IllegalStateException.class);
        verify(centers, never()).save(any());
    }

    @Test
    void updatesCenterDataKeepingItsElection() {
        var command = new CreateCenterCommand(" C03 ", "Centro Mixco Norte", "Nueva dir", "01", "0102");

        Center updated = new UpdateCenterHandler(centers, elections, coverage, territories).execute(mixco.id(), command);

        assertThat(updated.id()).isEqualTo(mixco.id());
        assertThat(updated.electionId()).isEqualTo(ELECTION);
        assertThat(updated.code()).isEqualTo("C03");
        assertThat(updated.name()).isEqualTo("Centro Mixco Norte");
    }

    @Test
    void rejectsADuplicatedCenterCodeOnUpdate() {
        when(centers.findByElectionIdAndCode(ELECTION, "C01")).thenReturn(Optional.of(guatemala1));
        var command = new CreateCenterCommand("C01", "Centro Mixco", "Dir", "01", "0102");

        assertThatThrownBy(() -> new UpdateCenterHandler(centers, elections, coverage, territories).execute(mixco.id(), command))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("code");
    }

    @Test
    void venuesAreFrozenOnceTheElectionIsScheduled() {
        when(elections.requireById(ELECTION)).thenReturn(Fixtures.electionSnapshot(ElectionState.PROGRAMADA));
        VotingTable table = new VotingTable(UUID.randomUUID(), mixco.id(), "T01", 10);
        when(tables.findById(table.id())).thenReturn(Optional.of(table));

        assertThatThrownBy(() -> new DeleteCenterHandler(centers, elections, coverage).execute(mixco.id()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new UpdateTableHandler(tables, centers, elections)
                .execute(table.id(), new CreateTableCommand("T01", 20)))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new DeleteTableHandler(tables, centers, elections).execute(table.id()))
                .isInstanceOf(IllegalStateException.class);
        verify(tables, never()).deleteById(any());
    }

    @Test
    void updatesAndDeletesTablesWhileInConfiguration() {
        VotingTable table = new VotingTable(UUID.randomUUID(), mixco.id(), "T01", 10);
        when(tables.findById(table.id())).thenReturn(Optional.of(table));

        VotingTable updated = new UpdateTableHandler(tables, centers, elections)
                .execute(table.id(), new CreateTableCommand("T01", 25));
        new DeleteTableHandler(tables, centers, elections).execute(table.id());

        assertThat(updated.capacity()).isEqualTo(25);
        verify(tables).deleteById(table.id());
    }

    @Test
    void rejectsADuplicatedTableCodeInTheSameCenter() {
        VotingTable table = new VotingTable(UUID.randomUUID(), mixco.id(), "T01", 10);
        VotingTable other = new VotingTable(UUID.randomUUID(), mixco.id(), "T02", 10);
        when(tables.findById(table.id())).thenReturn(Optional.of(table));
        when(tables.findByCenterIdAndCode(mixco.id(), "T02")).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> new UpdateTableHandler(tables, centers, elections)
                .execute(table.id(), new CreateTableCommand("T02", 10)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void listsCentersWithCapacityAsTheSumOfTheirTables() {
        when(tables.findByCenterId(mixco.id())).thenReturn(List.of(
                new VotingTable(UUID.randomUUID(), mixco.id(), "T02", 15),
                new VotingTable(UUID.randomUUID(), mixco.id(), "T01", 10)));

        var result = new ListCentersHandler(centers, tables, elections).execute(ELECTION, null, "0102");

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().capacity()).isEqualTo(25);
        assertThat(result.getFirst().tables()).extracting(VotingTable::code).containsExactly("T01", "T02");
    }

    @Test
    void occupancyReportAggregatesByMunicipalityAndFiltersAvailableCapacity() {
        VotingTable g1 = new VotingTable(UUID.randomUUID(), guatemala1.id(), "T01", 10);
        VotingTable g2 = new VotingTable(UUID.randomUUID(), guatemala2.id(), "T01", 10);
        VotingTable m1 = new VotingTable(UUID.randomUUID(), mixco.id(), "T01", 5);
        when(tables.findByCenterId(guatemala1.id())).thenReturn(List.of(g1));
        when(tables.findByCenterId(guatemala2.id())).thenReturn(List.of(g2));
        when(tables.findByCenterId(mixco.id())).thenReturn(List.of(m1));
        when(registrations.occupiedByTable(ELECTION)).thenReturn(Map.of(g1.id(), 4, g2.id(), 6, m1.id(), 5));
        var handler = new OccupancyReportHandler(centers, tables, elections, registrations);

        List<OccupancyRow> byMunicipality = handler.execute(
                new OccupancyReportQuery(ELECTION, "municipio", null, null, null, false));
        List<OccupancyRow> availableTables = handler.execute(
                new OccupancyReportQuery(ELECTION, "MESA", null, null, null, true));

        assertThat(byMunicipality).extracting(OccupancyRow::municipalityCode).containsExactly("0101", "0102");
        OccupancyRow guatemala = byMunicipality.getFirst();
        assertThat(guatemala.tables()).isEqualTo(2);
        assertThat(guatemala.capacity()).isEqualTo(20);
        assertThat(guatemala.registered()).isEqualTo(10);
        assertThat(guatemala.available()).isEqualTo(10);
        assertThat(guatemala.occupancyPercentage()).isEqualTo(50.0);
        assertThat(guatemala.centerId()).isNull();
        assertThat(availableTables).extracting(OccupancyRow::tableId).containsExactly(g1.id(), g2.id());
    }

    @Test
    void occupancyReportRejectsUnknownLevels() {
        var handler = new OccupancyReportHandler(centers, tables, elections, registrations);

        assertThatThrownBy(() -> handler.execute(new OccupancyReportQuery(ELECTION, "PAIS", null, null, null, false)))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
