package TSE.GT.gestion.usecases.requests;

import TSE.GT.electorado.core.moduleapi.CitizenRegistry;
import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.gestion.core.moduleapi.PartyQueryApi;
import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.gestion.core.moduleapi.VenueQueryApi;
import TSE.GT.gestion.domain.*;
import TSE.GT.gestion.usecases.candidacies.getcandidacy.core.GetCandidacyHandler;
import TSE.GT.gestion.usecases.candidacies.listcandidacies.core.ListCandidaciesHandler;
import TSE.GT.gestion.usecases.candidacies.listcandidacies.core.ListCandidaciesQuery;
import TSE.GT.gestion.usecases.candidacies.registercandidacy.core.CandidacyRequirements;
import TSE.GT.gestion.usecases.candidacies.resubmitcandidacy.core.ResubmitCandidacyCommand;
import TSE.GT.gestion.usecases.candidacies.resubmitcandidacy.core.ResubmitCandidacyHandler;
import TSE.GT.gestion.usecases.parties.getparty.core.GetPartyHandler;
import TSE.GT.gestion.usecases.parties.listparties.core.ListPartiesHandler;
import TSE.GT.gestion.usecases.parties.registerparty.core.RegisterPartyCommand;
import TSE.GT.gestion.usecases.parties.resubmitparty.core.ResubmitPartyHandler;
import TSE.GT.platform.files.domain.StoredFileRepository;
import TSE.GT.platform.files.infrastructure.FileReferenceApiImpl;
import TSE.GT.support.Fixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.AccessDeniedException;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class RequestCorrectionAndVisibilityTest {
    private static final UUID ELECTION = Fixtures.ELECTION_ID;
    private static final String REP = Fixtures.REP_CUI;
    private static final Clock BEFORE_PARTY_DEADLINE = Fixtures.clock("2026-09-20T12:00:00Z");
    private static final Clock BEFORE_CANDIDACY_DEADLINE = Fixtures.clock("2026-10-10T12:00:00Z");

    private final PartyRepository parties = mock(PartyRepository.class);
    private final PartyReviewRepository partyReviews = mock(PartyReviewRepository.class);
    private final CandidacyRepository candidacies = mock(CandidacyRepository.class);
    private final CandidacyReviewRepository candidacyReviews = mock(CandidacyReviewRepository.class);
    private final ElectionQueryApi elections = mock(ElectionQueryApi.class);
    private final PartyQueryApi partyQuery = mock(PartyQueryApi.class);
    private final CitizenRegistry citizens = mock(CitizenRegistry.class);
    private final VenueQueryApi venues = mock(VenueQueryApi.class);
    private final StoredFileRepository files = mock(StoredFileRepository.class);

    @BeforeEach
    void setUp() {
        when(elections.requireById(ELECTION)).thenReturn(Fixtures.electionSnapshot(ElectionState.CONFIGURACION));
        when(files.findById(Fixtures.LOGO_ID)).thenReturn(Optional.of(Fixtures.file(Fixtures.LOGO_ID, "LOGO", REP)));
        when(files.findById(Fixtures.DOC_ID)).thenReturn(Optional.of(Fixtures.file(Fixtures.DOC_ID, "PARTY_DOC", REP)));
        when(files.findById(Fixtures.PHOTO_ID)).thenReturn(Optional.of(Fixtures.file(Fixtures.PHOTO_ID, "PHOTO", REP)));
        when(files.findById(Fixtures.LEGAL_ID)).thenReturn(Optional.of(Fixtures.file(Fixtures.LEGAL_ID, "LEGAL_DOC", REP)));
        when(parties.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(candidacies.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private ResubmitPartyHandler partyHandler(Clock clock) {
        return new ResubmitPartyHandler(parties, partyReviews, elections, new FileReferenceApiImpl(files), clock);
    }

    private RegisterPartyCommand partyCommand(String name, String acronym) {
        return new RegisterPartyCommand(name, acronym, "22223333", Fixtures.LOGO_ID, Fixtures.DOC_ID);
    }

    @Test
    void domainOnlyAllowsResubmittingObservedRequests() {
        Party pending = Fixtures.party(Fixtures.PARTY_ID, Party.PartyStatus.PENDIENTE, REP);

        assertThatThrownBy(() -> pending.resubmit("X", "X", "11111111", Fixtures.LOGO_ID, Fixtures.DOC_ID))
                .isInstanceOf(IllegalStateException.class);
        Party resubmitted = Fixtures.party(Fixtures.PARTY_ID, Party.PartyStatus.OBSERVADO, REP)
                .resubmit("  Nuevo  ", " NV ", "11111111", Fixtures.LOGO_ID, Fixtures.DOC_ID);
        assertThat(resubmitted.status()).isEqualTo(Party.PartyStatus.PENDIENTE);
        assertThat(resubmitted.name()).isEqualTo("Nuevo");
        assertThat(resubmitted.representativeCui()).isEqualTo(REP);
    }

    @Test
    void representativeCorrectsAnObservedPartyAndTheHistoryRecordsIt() {
        Party observed = Fixtures.party(Fixtures.PARTY_ID, Party.PartyStatus.OBSERVADO, REP);
        when(parties.findById(observed.id())).thenReturn(Optional.of(observed));
        when(parties.findByElection(ELECTION)).thenReturn(List.of(observed));

        Party saved = partyHandler(BEFORE_PARTY_DEADLINE).execute(observed.id(), REP, partyCommand("Partido Corregido", "PCO"));

        assertThat(saved.status()).isEqualTo(Party.PartyStatus.PENDIENTE);
        assertThat(saved.name()).isEqualTo("Partido Corregido");
        assertThat(saved.phone()).isEqualTo("22223333");
        ArgumentCaptor<PartyReview> history = ArgumentCaptor.forClass(PartyReview.class);
        verify(partyReviews).save(history.capture());
        assertThat(history.getValue().fromStatus()).isEqualTo(Party.PartyStatus.OBSERVADO);
        assertThat(history.getValue().toStatus()).isEqualTo(Party.PartyStatus.PENDIENTE);
    }

    @Test
    void partyCorrectionRevalidatesUniquenessAgainstOtherActivePartiesOnly() {
        Party observed = Fixtures.party(Fixtures.PARTY_ID, Party.PartyStatus.OBSERVADO, REP);
        Party rejected = new Party(UUID.randomUUID(), ELECTION, "Partido Libre", "PL", "11111111",
                Fixtures.LOGO_ID, Fixtures.DOC_ID, "2000000000077", Party.PartyStatus.RECHAZADO, 0, Instant.now());
        Party active = new Party(Fixtures.PARTY_2_ID, ELECTION, "Partido Activo", "PA", "11111111",
                Fixtures.LOGO_ID, Fixtures.DOC_ID, "2000000000078", Party.PartyStatus.APROBADO, 0, Instant.now());
        when(parties.findById(observed.id())).thenReturn(Optional.of(observed));
        when(parties.findByElection(ELECTION)).thenReturn(List.of(observed, rejected, active));

        assertThatThrownBy(() -> partyHandler(BEFORE_PARTY_DEADLINE)
                .execute(observed.id(), REP, partyCommand(" partido activo ", "NEW")))
                .isInstanceOf(IllegalStateException.class);
        Party saved = partyHandler(BEFORE_PARTY_DEADLINE).execute(observed.id(), REP, partyCommand("Partido Libre", "PL"));
        assertThat(saved.acronym()).isEqualTo("PL");
    }

    @Test
    void onlyTheRepresentativeCanCorrectAPartyAndOnlyBeforeTheDeadline() {
        Party observed = Fixtures.party(Fixtures.PARTY_ID, Party.PartyStatus.OBSERVADO, REP);
        when(parties.findById(observed.id())).thenReturn(Optional.of(observed));
        when(parties.findByElection(ELECTION)).thenReturn(List.of(observed));

        assertThatThrownBy(() -> partyHandler(BEFORE_PARTY_DEADLINE).execute(observed.id(), "2000000000999", partyCommand("A", "B")))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> partyHandler(BEFORE_CANDIDACY_DEADLINE).execute(observed.id(), REP, partyCommand("A", "B")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("deadline");
        verify(parties, never()).save(any());
    }

    private Candidacy observedMayoral() {
        return new Candidacy(UUID.randomUUID(), ELECTION, Fixtures.PARTY_ID, "2000000000050", "Candidata",
                Position.ALCALDIA, "0101", Candidacy.Status.OBSERVADO, Fixtures.PHOTO_ID, Fixtures.LEGAL_ID, 0,
                Instant.parse("2026-10-05T12:00:00Z"));
    }

    private ResubmitCandidacyHandler candidacyHandler() {
        CandidacyRequirements requirements = new CandidacyRequirements(candidacies, elections, partyQuery, citizens,
                venues, new FileReferenceApiImpl(files), BEFORE_CANDIDACY_DEADLINE, new CandidateEligibilityPolicy());
        return new ResubmitCandidacyHandler(candidacies, candidacyReviews, requirements, BEFORE_CANDIDACY_DEADLINE);
    }

    @Test
    void representativeCorrectsAnObservedCandidacyWithoutConflictingWithItself() {
        Candidacy observed = observedMayoral();
        Party approved = Fixtures.party(Fixtures.PARTY_ID, Party.PartyStatus.APROBADO, REP);
        when(candidacies.findById(observed.id())).thenReturn(Optional.of(observed));
        when(candidacies.findByElection(ELECTION, null, null, null)).thenReturn(List.of(observed));
        when(partyQuery.requireById(Fixtures.PARTY_ID)).thenReturn(Fixtures.partySummary(approved));
        when(partyQuery.isRepresentative(Fixtures.PARTY_ID, REP)).thenReturn(true);
        when(citizens.findByCui("2000000000050"))
                .thenReturn(Optional.of(new CitizenRegistry.Citizen("2000000000050", LocalDate.of(1980, 1, 1), true)));
        when(venues.hasCenterInMunicipality(ELECTION, "0101")).thenReturn(true);

        Candidacy saved = candidacyHandler().execute(observed.id(), REP, new ResubmitCandidacyCommand(
                "2000000000050", "  Candidata Corregida ", Position.ALCALDIA, "0101", Fixtures.PHOTO_ID, Fixtures.LEGAL_ID));

        assertThat(saved.status()).isEqualTo(Candidacy.Status.PENDIENTE);
        assertThat(saved.candidateName()).isEqualTo("Candidata Corregida");
        assertThat(saved.partyId()).isEqualTo(Fixtures.PARTY_ID);
        verify(candidacyReviews).save(any());
    }

    @Test
    void candidacyCorrectionRevalidatesRulesAndRejectsNonObservedRequests() {
        Candidacy observed = observedMayoral();
        Party approved = Fixtures.party(Fixtures.PARTY_ID, Party.PartyStatus.APROBADO, REP);
        when(candidacies.findById(observed.id())).thenReturn(Optional.of(observed));
        when(candidacies.findByElection(ELECTION, null, null, null)).thenReturn(List.of(observed));
        when(partyQuery.requireById(Fixtures.PARTY_ID)).thenReturn(Fixtures.partySummary(approved));
        when(partyQuery.isRepresentative(Fixtures.PARTY_ID, REP)).thenReturn(true);
        when(venues.hasCenterInMunicipality(ELECTION, "0999")).thenReturn(false);
        when(citizens.findByCui(anyString()))
                .thenReturn(Optional.of(new CitizenRegistry.Citizen("2000000000050", LocalDate.of(1980, 1, 1), true)));

        assertThatThrownBy(() -> candidacyHandler().execute(observed.id(), REP, new ResubmitCandidacyCommand(
                "2000000000050", "Candidata", Position.ALCALDIA, "0999", Fixtures.PHOTO_ID, Fixtures.LEGAL_ID)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("voting center");

        Candidacy approvedCandidacy = Fixtures.presidential(UUID.randomUUID(), Fixtures.PARTY_ID.toString(), "P", "2000000000051");
        when(candidacies.findById(approvedCandidacy.id())).thenReturn(Optional.of(approvedCandidacy));
        assertThatThrownBy(() -> candidacyHandler().execute(approvedCandidacy.id(), REP, new ResubmitCandidacyCommand(
                "2000000000051", "P", Position.PRESIDENCIA, null, Fixtures.PHOTO_ID, Fixtures.LEGAL_ID)))
                .isInstanceOf(IllegalStateException.class);
        verify(candidacies, never()).save(any());
    }

    @Test
    void representativeOnlySeesOwnPartiesWhileStaffSeesAll() {
        Party own = Fixtures.party(Fixtures.PARTY_ID, Party.PartyStatus.OBSERVADO, REP);
        Party other = new Party(Fixtures.PARTY_2_ID, ELECTION, "Otro", "OT", "11111111", Fixtures.LOGO_ID,
                Fixtures.DOC_ID, "2000000000078", Party.PartyStatus.PENDIENTE, 0, Instant.now());
        when(parties.findByElection(ELECTION)).thenReturn(List.of(own, other));
        when(parties.findById(other.id())).thenReturn(Optional.of(other));
        when(parties.findById(own.id())).thenReturn(Optional.of(own));
        var list = new ListPartiesHandler(parties);
        var get = new GetPartyHandler(parties, partyReviews);

        assertThat(list.execute(ELECTION, null, REP)).containsExactly(own);
        assertThat(list.execute(ELECTION, Party.PartyStatus.PENDIENTE, null)).containsExactly(other);
        assertThat(get.execute(own.id(), REP).party()).isEqualTo(own);
        assertThatThrownBy(() -> get.execute(other.id(), REP)).isInstanceOf(AccessDeniedException.class);
        assertThat(get.execute(other.id(), null).party()).isEqualTo(other);
    }

    @Test
    void representativeOnlySeesCandidaciesOfTheirParty() {
        Candidacy own = observedMayoral();
        Candidacy foreign = Fixtures.mayoral(UUID.randomUUID(), Fixtures.PARTY_2_ID, "0101", "Ajena", "2000000000060");
        when(candidacies.findByElection(ELECTION, null, null, null)).thenReturn(List.of(own, foreign));
        when(candidacies.findById(foreign.id())).thenReturn(Optional.of(foreign));
        when(partyQuery.isRepresentative(Fixtures.PARTY_ID, REP)).thenReturn(true);
        when(partyQuery.isRepresentative(Fixtures.PARTY_2_ID, REP)).thenReturn(false);

        var result = new ListCandidaciesHandler(candidacies, partyQuery)
                .execute(new ListCandidaciesQuery(ELECTION, null, null, null, REP));

        assertThat(result).containsExactly(own);
        assertThatThrownBy(() -> new GetCandidacyHandler(candidacies, candidacyReviews, partyQuery).execute(foreign.id(), REP))
                .isInstanceOf(AccessDeniedException.class);
    }
}
