package TSE.GT.results;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import TSE.GT.gestion.core.moduleapi.CandidacyQueryApi;
import TSE.GT.gestion.domain.Candidacy;
import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.gestion.core.moduleapi.PartyQueryApi;
import TSE.GT.gestion.domain.Party;
import TSE.GT.results.domain.ElectionResult;
import TSE.GT.results.domain.ElectionResultRepository;
import TSE.GT.results.domain.PublicationStatus;
import TSE.GT.results.domain.ResultLine;
import TSE.GT.results.domain.ResultLineRepository;
import TSE.GT.results.usecases.tally.core.TallyHandler;
import TSE.GT.support.Fixtures;
import TSE.GT.gestion.core.moduleapi.VenueSnapshotApi;
import TSE.GT.voting.core.moduleapi.VotingQueryApi;
import TSE.GT.voting.core.moduleapi.VotingQueryApi.AcceptedBallot;
import TSE.GT.voting.core.moduleapi.VotingQueryApi.SelectionSnapshot;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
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
        CandidacyQueryApi candidacies = mock(CandidacyQueryApi.class);
        PartyQueryApi parties = mock(PartyQueryApi.class);
        VenueSnapshotApi venues = mock(VenueSnapshotApi.class);

        Candidacy pres = Fixtures.presidential(PRES_ID, Fixtures.PARTY_ID.toString(),
                "Candidato Presidencial", "2000000000007");
        Candidacy mayor1 = Fixtures.mayoral(MAYOR_1_ID, Fixtures.PARTY_ID, "0101", "Alcalde Uno", "2000000000010");
        Candidacy mayor2 = Fixtures.mayoral(MAYOR_2_ID, Fixtures.PARTY_2_ID, "0101", "Alcalde Dos", "2000000000011");
        Candidacy mayor3 = Fixtures.mayoral(MAYOR_3_ID, Fixtures.PARTY_ID, "0201", "Alcalde Tres", "2000000000012");
        when(candidacies.approvedForElection(Fixtures.ELECTION_ID)).thenReturn(List.of(Fixtures.candidacySummary(pres), Fixtures.candidacySummary(mayor1), Fixtures.candidacySummary(mayor2), Fixtures.candidacySummary(mayor3)));

        Party p1 = Fixtures.party(Fixtures.PARTY_ID, Party.PartyStatus.APROBADO, Fixtures.REP_CUI);
        Party p2 = new Party(Fixtures.PARTY_2_ID, Fixtures.ELECTION_ID, "Movimiento Cívico Demo", "MCD",
                "22222222", Fixtures.LOGO_ID, Fixtures.DOC_ID, "2000000000002", Party.PartyStatus.APROBADO,
                0, Instant.parse("2026-10-02T12:00:00Z"));
        when(parties.requireById(Fixtures.PARTY_ID)).thenReturn(Fixtures.partySummary(p1));
        when(parties.requireById(Fixtures.PARTY_2_ID)).thenReturn(Fixtures.partySummary(p2));

        when(venues.snapshot(Fixtures.ELECTION_ID)).thenReturn(List.of(
                new VenueSnapshotApi.VenueTableSnapshot(UUID.randomUUID(), UUID.randomUUID(), "C01", "T01", "01", "0101", 300),
                new VenueSnapshotApi.VenueTableSnapshot(UUID.randomUUID(), UUID.randomUUID(), "C05", "T09", "02", "0201", 300)));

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
        new TallyHandler(voting, results, lines, candidacies, parties, venues)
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
        CandidacyQueryApi candidacies = mock(CandidacyQueryApi.class);
        PartyQueryApi parties = mock(PartyQueryApi.class);
        VenueSnapshotApi venues = mock(VenueSnapshotApi.class);

        Candidacy pres = Fixtures.presidential(PRES_ID, Fixtures.PARTY_ID.toString(), "Candidato", "2000000000007");
        Candidacy mayor = Fixtures.mayoral(MAYOR_1_ID, Fixtures.PARTY_ID, "0101", "Alcalde", "2000000000010");
        when(candidacies.approvedForElection(Fixtures.ELECTION_ID)).thenReturn(List.of(Fixtures.candidacySummary(pres), Fixtures.candidacySummary(mayor)));
        when(parties.requireById(Fixtures.PARTY_ID)).thenReturn(Fixtures.partySummary(Fixtures.party(Fixtures.PARTY_ID, Party.PartyStatus.APROBADO, Fixtures.REP_CUI)));
        when(venues.snapshot(Fixtures.ELECTION_ID)).thenReturn(List.of());
        when(voting.acceptedBallotsForElection(Fixtures.ELECTION_ID)).thenReturn(List.of());

        new TallyHandler(voting, results, lines, candidacies, parties, venues)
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
