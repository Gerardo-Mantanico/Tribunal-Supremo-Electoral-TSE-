package TSE.votacion.voting;

import TSE.votacion.replica.core.moduleapi.RegistrationQueryApi;
import TSE.votacion.replica.core.moduleapi.BallotApi;
import TSE.votacion.replica.core.moduleapi.ElectionQueryApi;
import TSE.votacion.replica.core.moduleapi.ElectionState;
import TSE.votacion.replica.core.moduleapi.Position;
import TSE.votacion.support.Fixtures;
import TSE.votacion.voting.usecases.getballot.core.GetBallotHandler;
import TSE.votacion.voting.usecases.getballot.http.GetBallotEndpoint;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GetBallotEndpointTest {
    private static final String CITIZEN_CUI = "2000000000021";
    private static final UUID TABLE_ID = UUID.fromString("50000000-0000-0000-0000-000000000001");
    private static final UUID CENTER_ID = UUID.fromString("60000000-0000-0000-0000-000000000001");
    private static final UUID CANDIDACY_ID = UUID.fromString("30000000-0000-0000-0000-000000000001");

    private final ElectionQueryApi elections = mock(ElectionQueryApi.class);
    private final RegistrationQueryApi registrations = mock(RegistrationQueryApi.class);
    private final BallotApi ballotApi = mock(BallotApi.class);
    private final GetBallotHandler handler = new GetBallotHandler(elections, registrations, ballotApi,
            Fixtures.clock("2026-11-15T14:00:00Z"));
    private final GetBallotEndpoint endpoint = new GetBallotEndpoint(handler);

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void returnsBallotForAuthenticatedCitizenAssignment() {
        authenticateCitizen();
        when(elections.requireById(Fixtures.ELECTION_ID))
                .thenReturn(Fixtures.electionSnapshot(ElectionState.ABIERTA));
        when(registrations.findAssignment(CITIZEN_CUI, Fixtures.ELECTION_ID))
                .thenReturn(new RegistrationQueryApi.Assignment(TABLE_ID, CENTER_ID, "0101"));
        BallotApi.BallotEntry entry = new BallotApi.BallotEntry(CANDIDACY_ID, Position.ALCALDIA, "0101",
                "Alcalde Demo", "Partido Demo", "PD", Fixtures.PHOTO_ID);
        when(ballotApi.ballotFor(Fixtures.ELECTION_ID, "0101")).thenReturn(List.of(entry));

        GetBallotEndpoint.BallotResponse response = endpoint.ballot(Fixtures.ELECTION_ID);

        assertEquals("0101", response.municipalityCode());
        assertEquals(List.of(entry), response.entries());
        verify(registrations).findAssignment(CITIZEN_CUI, Fixtures.ELECTION_ID);
    }

    @Test
    void doesNotReturnBallotOutsideVotingWindow() {
        authenticateCitizen();
        when(elections.requireById(Fixtures.ELECTION_ID))
                .thenReturn(Fixtures.electionSnapshot(ElectionState.ABIERTA));
        GetBallotEndpoint beforeStart = new GetBallotEndpoint(
                new GetBallotHandler(elections, registrations, ballotApi, Fixtures.clock("2026-11-15T11:59:59Z")));

        assertThrows(IllegalStateException.class, () -> beforeStart.ballot(Fixtures.ELECTION_ID));
        verifyNoInteractions(registrations, ballotApi);
    }

    private static void authenticateCitizen() {
        var authentication = new UsernamePasswordAuthenticationToken(CITIZEN_CUI, null,
                List.of(new SimpleGrantedAuthority("ROLE_CITIZEN")));
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
    }
}
