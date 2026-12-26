package TSE.votacion.results;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import TSE.votacion.replica.core.moduleapi.BallotApi;
import TSE.votacion.replica.core.moduleapi.BallotApi.BallotEntry;
import TSE.votacion.replica.core.moduleapi.Position;
import TSE.votacion.replica.core.moduleapi.TerritoryApi;
import TSE.votacion.results.domain.ElectionResult;
import TSE.votacion.results.domain.ElectionResultRepository;
import TSE.votacion.results.domain.PublicationStatus;
import TSE.votacion.results.domain.ResultLine;
import TSE.votacion.results.domain.ResultLineRepository;
import TSE.votacion.results.usecases.tally.core.TallyHandler;
import TSE.votacion.support.Fixtures;
import TSE.votacion.voting.core.moduleapi.VotingQueryApi;
import TSE.votacion.voting.core.moduleapi.VotingQueryApi.AcceptedBallot;
import TSE.votacion.voting.core.moduleapi.VotingQueryApi.SelectionSnapshot;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class TallyHandlerTest {
    private static final UUID PRES_ID = UUID.fromString("20000000-0000-0000-0000-000000000001");
    private static final UUID MAYOR_1_ID = UUID.fromString("30000000-0000-0000-0000-000000000001");
    private static final UUID MAYOR_2_ID = UUID.fromString("30000000-0000-0000-0000-000000000002");
    private static final UUID MAYOR_3_ID = UUID.fromString("30000000-0000-0000-0000-000000000003");

    @Test
    void aggregatesNationalDepartmentMunicipalAndBlankVotes() {
        VotingQueryApi voting = mock(VotingQueryApi.class);
        ElectionResultRepository results = mock(ElectionResultRepository.class);
        ResultLineRepository lines = mock(ResultLineRepository.class);
        BallotApi ballot = mock(BallotApi.class);
        TerritoryApi territory = mock(TerritoryApi.class);

        when(ballot.allEntries(Fixtures.ELECTION_ID)).thenReturn(List.of(
                entry(PRES_ID, Position.PRESIDENCIA, null, "Candidato Presidencial", "PAD", "Partido Alianza Demo"),
                entry(MAYOR_1_ID, Position.ALCALDIA, "0101", "Alcalde Uno", "PAD", "Partido Alianza Demo"),
                entry(MAYOR_2_ID, Position.ALCALDIA, "0101", "Alcalde Dos", "MCD", "Movimiento Cívico Demo"),
                entry(MAYOR_3_ID, Position.ALCALDIA, "0201", "Alcalde Tres", "PAD", "Partido Alianza Demo")));
        when(territory.departmentByMunicipality(Fixtures.ELECTION_ID)).thenReturn(Map.of("0101", "01", "0201", "02"));
        when(voting.acceptedBallotsForElection(Fixtures.ELECTION_ID)).thenReturn(List.of(
                new AcceptedBallot("0101", List.of(
                        new SelectionSnapshot(Position.PRESIDENCIA, PRES_ID, false),
                        new SelectionSnapshot(Position.ALCALDIA, MAYOR_1_ID, false))),
                new AcceptedBallot("0101", List.of(
                        new SelectionSnapshot(Position.PRESIDENCIA, null, true),
                        new SelectionSnapshot(Position.ALCALDIA, MAYOR_2_ID, false))),
                new AcceptedBallot("0201", List.of(
                        new SelectionSnapshot(Position.PRESIDENCIA, PRES_ID, false),
                        new SelectionSnapshot(Position.ALCALDIA, null, true)))));

        Instant talliedAt = Instant.parse("2026-11-15T22:00:00Z");
        new TallyHandler(voting, results, lines, ballot, territory)
                .tally(Fixtures.ELECTION_ID, talliedAt);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ResultLine>> linesCaptor = ArgumentCaptor.forClass(List.class);
        verify(lines).replaceForElection(eq(Fixtures.ELECTION_ID), linesCaptor.capture());
        List<ResultLine> generated = linesCaptor.getValue();
        assertEquals(15, generated.size());

        ResultLine nationalPres = find(generated, Position.PRESIDENCIA, "NACIONAL", null, PRES_ID);
        assertEquals(2, nationalPres.votes());
        assertEquals(3, nationalPres.totalBallots());
        assertEquals(new BigDecimal("66.67"), nationalPres.percentage());
        assertEquals("Candidato Presidencial", nationalPres.candidateLabel());
        assertEquals("PAD - Partido Alianza Demo", nationalPres.partyLabel());

        ResultLine nationalBlank = find(generated, Position.PRESIDENCIA, "NACIONAL", null, null);
        assertEquals(1, nationalBlank.votes());
        assertEquals("VOTO EN BLANCO", nationalBlank.candidateLabel());
        assertEquals(new BigDecimal("33.33"), nationalBlank.percentage());

        ResultLine dept01 = find(generated, Position.PRESIDENCIA, "DEPARTAMENTAL", "01", PRES_ID);
        assertEquals(1, dept01.votes());
        assertEquals(2, dept01.totalBallots());
        assertEquals(new BigDecimal("50.00"), dept01.percentage());

        ResultLine muni0201Pres = find(generated, Position.PRESIDENCIA, "MUNICIPAL", "0201", PRES_ID);
        assertEquals(1, muni0201Pres.votes());
        assertEquals(1, muni0201Pres.totalBallots());
        ResultLine muni0201MayoralBlank = find(generated, Position.ALCALDIA, "MUNICIPAL", "0201", null);
        assertEquals(1, muni0201MayoralBlank.votes());
        assertEquals(1, muni0201MayoralBlank.totalBallots());

        ResultLine mayor1Line = find(generated, Position.ALCALDIA, "MUNICIPAL", "0101", MAYOR_1_ID);
        assertEquals(1, mayor1Line.votes());
        assertEquals(2, mayor1Line.totalBallots());
        assertEquals(new BigDecimal("50.00"), mayor1Line.percentage());
        assertEquals("MCD - Movimiento Cívico Demo",
                find(generated, Position.ALCALDIA, "MUNICIPAL", "0101", MAYOR_2_ID).partyLabel());

        ResultLine mayor3Line = find(generated, Position.ALCALDIA, "MUNICIPAL", "0201", MAYOR_3_ID);
        assertEquals(0, mayor3Line.votes());
        assertEquals(1, mayor3Line.totalBallots());
        assertEquals(new BigDecimal("0.00"), mayor3Line.percentage());

        ArgumentCaptor<ElectionResult> resultCaptor = ArgumentCaptor.forClass(ElectionResult.class);
        verify(results).save(resultCaptor.capture());
        assertEquals(PublicationStatus.SIN_PUBLICAR, resultCaptor.getValue().status());
        assertEquals(talliedAt, resultCaptor.getValue().talliedAt());
    }

    @Test
    void handlesElectionWithoutBallotsWithZeroPercentages() {
        VotingQueryApi voting = mock(VotingQueryApi.class);
        ElectionResultRepository results = mock(ElectionResultRepository.class);
        ResultLineRepository lines = mock(ResultLineRepository.class);
        BallotApi ballot = mock(BallotApi.class);
        TerritoryApi territory = mock(TerritoryApi.class);

        when(ballot.allEntries(Fixtures.ELECTION_ID)).thenReturn(List.of(
                entry(PRES_ID, Position.PRESIDENCIA, null, "Candidato", "PAD", "Partido Alianza Demo"),
                entry(MAYOR_1_ID, Position.ALCALDIA, "0101", "Alcalde", "PAD", "Partido Alianza Demo")));
        when(territory.departmentByMunicipality(Fixtures.ELECTION_ID)).thenReturn(Map.of());
        when(voting.acceptedBallotsForElection(Fixtures.ELECTION_ID)).thenReturn(List.of());

        new TallyHandler(voting, results, lines, ballot, territory)
                .tally(Fixtures.ELECTION_ID, Instant.parse("2026-11-15T22:00:00Z"));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<ResultLine>> captor = ArgumentCaptor.forClass(List.class);
        verify(lines).replaceForElection(eq(Fixtures.ELECTION_ID), captor.capture());
        List<ResultLine> generated = captor.getValue();
        assertEquals(4, generated.size());
        assertTrue(generated.stream().allMatch(line -> line.votes() == 0 && line.totalBallots() == 0
                && line.percentage().compareTo(BigDecimal.ZERO.setScale(2)) == 0));
        verify(results).save(any(ElectionResult.class));
    }

    private static BallotEntry entry(UUID id, Position position, String municipality, String name, String acronym,
                                     String party) {
        return new BallotEntry(id, position, municipality, name, party, acronym, Fixtures.PHOTO_ID);
    }

    private static ResultLine find(List<ResultLine> lines, Position position, String scope,
                                   String scopeCode, UUID candidacyId) {
        return lines.stream()
                .filter(line -> line.position() == position && line.scope().equals(scope)
                        && java.util.Objects.equals(line.scopeCode(), scopeCode)
                        && java.util.Objects.equals(line.candidacyId(), candidacyId))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Result line not found: " + position + "/" + scope + "/" + scopeCode));
    }
}
