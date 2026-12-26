package TSE.GT.gestion.usecases.requests;

import TSE.GT.electorado.core.moduleapi.IdentityQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.gestion.core.moduleapi.PartyQueryApi;
import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.gestion.domain.*;
import TSE.GT.gestion.usecases.candidacies.reviewcandidacy.core.ReviewCandidacyCommand;
import TSE.GT.gestion.usecases.candidacies.reviewcandidacy.core.ReviewCandidacyHandler;
import TSE.GT.gestion.usecases.parties.reviewparty.core.ReviewPartyCommand;
import TSE.GT.gestion.usecases.parties.reviewparty.core.ReviewPartyHandler;
import TSE.GT.gestion.core.event.ReviewResolved;
import TSE.GT.platform.messaging.EventPublisher;
import TSE.GT.support.Fixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Flujo de revisión (§4 y §5): solo desde PENDIENTE y solo con la elección en CONFIGURACION. */
class ReviewRequestHandlersTest {
    private static final Clock CLOCK = Fixtures.clock("2026-10-10T12:00:00Z");
    private static final UUID CANDIDACY_ID = UUID.randomUUID();

    private final PartyRepository parties = mock(PartyRepository.class);
    private final PartyReviewRepository partyReviews = mock(PartyReviewRepository.class);
    private final CandidacyRepository candidacies = mock(CandidacyRepository.class);
    private final CandidacyReviewRepository candidacyReviews = mock(CandidacyReviewRepository.class);
    private final ElectionQueryApi elections = mock(ElectionQueryApi.class);
    private final PartyQueryApi partyQuery = mock(PartyQueryApi.class);
    private final IdentityQueryApi identities = mock(IdentityQueryApi.class);
    private final EventPublisher events = mock(EventPublisher.class);
    private final ReviewPartyHandler reviewParty =
            new ReviewPartyHandler(parties, partyReviews, elections, identities, events, CLOCK);
    private final ReviewCandidacyHandler reviewCandidacy = new ReviewCandidacyHandler(
            candidacies, candidacyReviews, elections, partyQuery, identities, events, CLOCK);

    @BeforeEach
    void setUp() {
        givenElection(ElectionState.CONFIGURACION);
        when(identities.findByCui(Fixtures.REP_CUI)).thenReturn(Optional.of(
                new IdentityQueryApi.CitizenAccount(Fixtures.REP_CUI, Fixtures.REP_CUI, "rep@demo.gt")));
        when(partyQuery.requireById(Fixtures.PARTY_ID)).thenReturn(Fixtures.partySummary(
                Fixtures.party(Fixtures.PARTY_ID, Party.PartyStatus.APROBADO, Fixtures.REP_CUI)));
        when(parties.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(candidacies.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void pendingRequestsAreReviewedRecordedAndNotified() {
        givenParty(Party.PartyStatus.PENDIENTE);
        givenCandidacy(Candidacy.Status.PENDIENTE);

        assertThat(approveParty().status()).isEqualTo(Party.PartyStatus.APROBADO);
        assertThat(approveCandidacy().status()).isEqualTo(Candidacy.Status.APROBADO);
        verify(partyReviews).save(any());
        verify(candidacyReviews).save(any());
        verify(events).publish(ReviewResolved.TYPE, new ReviewResolved(ReviewResolved.Process.PARTIDO, Fixtures.PARTY_ID,
                Fixtures.ELECTION_ID, "Partido Alianza Demo", "PENDIENTE", "APROBADO", null, "rep@demo.gt"));
        verify(events).publish(ReviewResolved.TYPE, new ReviewResolved(ReviewResolved.Process.CANDIDATURA,
                CANDIDACY_ID, Fixtures.ELECTION_ID, "Candidata", "PENDIENTE", "APROBADO", null, "rep@demo.gt"));
    }

    @ParameterizedTest
    @EnumSource(value = ElectionState.class, names = "CONFIGURACION", mode = EnumSource.Mode.EXCLUDE)
    void requestsCannotBeReviewedOutsideConfiguration(ElectionState state) {
        givenElection(state);
        givenParty(Party.PartyStatus.PENDIENTE);
        givenCandidacy(Candidacy.Status.PENDIENTE);

        assertThatThrownBy(this::approveParty).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(this::approveCandidacy).isInstanceOf(IllegalStateException.class);
        assertNothingChanged();
    }

    @Test
    void observedRequestsMustBeCorrectedBeforeBeingReviewedAgain() {
        givenParty(Party.PartyStatus.OBSERVADO);
        givenCandidacy(Candidacy.Status.OBSERVADO);

        assertThatThrownBy(this::approveParty).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(this::approveCandidacy).isInstanceOf(IllegalStateException.class);
        assertNothingChanged();
    }

    private void assertNothingChanged() {
        verify(parties, never()).save(any());
        verify(candidacies, never()).save(any());
        verifyNoInteractions(partyReviews, candidacyReviews, events);
    }

    private Party approveParty() {
        return reviewParty.execute(Fixtures.PARTY_ID, "reviewer",
                new ReviewPartyCommand(Party.PartyStatus.APROBADO, null));
    }

    private Candidacy approveCandidacy() {
        return reviewCandidacy.execute(CANDIDACY_ID, "reviewer",
                new ReviewCandidacyCommand(Candidacy.Status.APROBADO, null));
    }

    private void givenElection(ElectionState state) {
        when(elections.requireById(Fixtures.ELECTION_ID)).thenReturn(Fixtures.electionSnapshot(state));
    }

    private void givenParty(Party.PartyStatus status) {
        when(parties.findById(Fixtures.PARTY_ID))
                .thenReturn(Optional.of(Fixtures.party(Fixtures.PARTY_ID, status, Fixtures.REP_CUI)));
    }

    private void givenCandidacy(Candidacy.Status status) {
        when(candidacies.findById(CANDIDACY_ID)).thenReturn(Optional.of(new Candidacy(CANDIDACY_ID,
                Fixtures.ELECTION_ID, Fixtures.PARTY_ID, "2000000000020", "Candidata", Position.PRESIDENCIA, null,
                status, Fixtures.PHOTO_ID, Fixtures.LEGAL_ID, 0, Instant.parse("2026-10-08T12:00:00Z"))));
    }
}
