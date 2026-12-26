package TSE.votacion.results;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import TSE.votacion.platform.messaging.EventPublisher;
import TSE.votacion.replica.core.moduleapi.ElectionCommandApi;
import TSE.votacion.replica.core.moduleapi.ElectionQueryApi;
import TSE.votacion.replica.core.moduleapi.ElectionState;
import TSE.votacion.results.core.event.FinalResultsPublished;
import TSE.votacion.results.domain.ElectionResult;
import TSE.votacion.results.domain.ElectionResultRepository;
import TSE.votacion.results.domain.PublicationStatus;
import TSE.votacion.results.usecases.publishresults.core.PublishResultsHandler;
import TSE.votacion.support.Fixtures;

import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PublishResultsHandlerTest {
    private final ElectionResultRepository repository = mock(ElectionResultRepository.class);
    private final ElectionQueryApi elections = mock(ElectionQueryApi.class);
    private final ElectionCommandApi commands = mock(ElectionCommandApi.class);
    private final EventPublisher events = mock(EventPublisher.class);
    private final Instant now = Instant.parse("2026-11-15T22:30:00Z");
    private final PublishResultsHandler handler = new PublishResultsHandler(
            repository, elections, commands, events, Fixtures.clock(now.toString()));

    @Test
    void preliminaryPublishesUnpublishedResult() {
        when(elections.requireById(Fixtures.ELECTION_ID)).thenReturn(Fixtures.electionSnapshot(ElectionState.CERRADA));
        ElectionResult current = new ElectionResult(Fixtures.ELECTION_ID, PublicationStatus.SIN_PUBLICAR,
                Instant.parse("2026-11-15T22:00:00Z"), null, null);
        when(repository.findForUpdate(Fixtures.ELECTION_ID)).thenReturn(Optional.of(current));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        ElectionResult saved = handler.preliminary(Fixtures.ELECTION_ID);

        assertEquals(PublicationStatus.PRELIMINAR, saved.status());
        assertEquals(now, saved.preliminaryPublishedAt());
        assertEquals(current.talliedAt(), saved.talliedAt());
        verify(commands, never()).markPublished(any());
        verifyNoInteractions(events);
    }

    @Test
    void preliminaryValidatesStateAndCurrentPublicationStatus() {
        when(elections.requireById(Fixtures.ELECTION_ID)).thenReturn(Fixtures.electionSnapshot(ElectionState.ABIERTA));
        assertThrows(IllegalStateException.class, () -> handler.preliminary(Fixtures.ELECTION_ID));

        when(elections.requireById(Fixtures.ELECTION_ID)).thenReturn(Fixtures.electionSnapshot(ElectionState.CERRADA));
        when(repository.findForUpdate(Fixtures.ELECTION_ID)).thenReturn(Optional.of(
                new ElectionResult(Fixtures.ELECTION_ID, PublicationStatus.PRELIMINAR,
                        Instant.parse("2026-11-15T22:00:00Z"), now, null)));
        assertThrows(IllegalStateException.class, () -> handler.preliminary(Fixtures.ELECTION_ID));

        when(repository.findForUpdate(Fixtures.ELECTION_ID)).thenReturn(Optional.empty());
        assertThrows(NoSuchElementException.class, () -> handler.preliminary(Fixtures.ELECTION_ID));
    }

    @Test
    void finalPublishesPreliminaryResultAndMarksElectionPublished() {
        when(elections.requireById(Fixtures.ELECTION_ID)).thenReturn(Fixtures.electionSnapshot(ElectionState.CERRADA));
        Instant preliminaryAt = Instant.parse("2026-11-15T22:10:00Z");
        ElectionResult current = new ElectionResult(Fixtures.ELECTION_ID, PublicationStatus.PRELIMINAR,
                Instant.parse("2026-11-15T22:00:00Z"), preliminaryAt, null);
        when(repository.findForUpdate(Fixtures.ELECTION_ID)).thenReturn(Optional.of(current));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        ElectionResult saved = handler.finalResults(Fixtures.ELECTION_ID);

        assertEquals(PublicationStatus.DEFINITIVO, saved.status());
        assertEquals(preliminaryAt, saved.preliminaryPublishedAt());
        assertEquals(now, saved.finalPublishedAt());
        verify(commands).markPublished(Fixtures.ELECTION_ID);
        verify(events).publish(FinalResultsPublished.TYPE, new FinalResultsPublished(Fixtures.ELECTION_ID, now));
        ArgumentCaptor<ElectionResult> captor = ArgumentCaptor.forClass(ElectionResult.class);
        verify(repository).save(captor.capture());
        assertEquals(PublicationStatus.DEFINITIVO, captor.getValue().status());
    }

    @Test
    void finalRequiresClosedElectionAndPreliminaryPublication() {
        when(elections.requireById(Fixtures.ELECTION_ID)).thenReturn(Fixtures.electionSnapshot(ElectionState.ABIERTA));
        assertThrows(IllegalStateException.class, () -> handler.finalResults(Fixtures.ELECTION_ID));

        when(elections.requireById(Fixtures.ELECTION_ID)).thenReturn(Fixtures.electionSnapshot(ElectionState.CERRADA));
        when(repository.findForUpdate(Fixtures.ELECTION_ID)).thenReturn(Optional.of(
                new ElectionResult(Fixtures.ELECTION_ID, PublicationStatus.SIN_PUBLICAR,
                        Instant.parse("2026-11-15T22:00:00Z"), null, null)));
        assertThrows(IllegalStateException.class, () -> handler.finalResults(Fixtures.ELECTION_ID));
        verify(commands, never()).markPublished(any());
        verifyNoInteractions(events);
    }
}
