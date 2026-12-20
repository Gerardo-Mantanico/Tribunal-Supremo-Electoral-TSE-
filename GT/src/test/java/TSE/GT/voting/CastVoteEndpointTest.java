package TSE.GT.voting;

import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.platform.shared.security.CurrentUser;
import TSE.GT.voting.usecases.castvote.core.CastVoteCommand;
import TSE.GT.voting.usecases.castvote.core.CastVoteHandler;
import TSE.GT.voting.usecases.castvote.core.CastVoteResult;
import TSE.GT.voting.usecases.castvote.http.CastVoteEndpoint;
import TSE.GT.voting.usecases.castvote.http.CastVoteRequest;
import TSE.GT.voting.usecases.castvote.http.CastVoteResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CastVoteEndpointTest {
    private static final String CITIZEN_CUI = "2000000000021";
    private static final UUID CANDIDACY_ID = UUID.fromString("30000000-0000-0000-0000-000000000001");
    private final CastVoteHandler handler = mock(CastVoteHandler.class);
    private final CastVoteEndpoint endpoint = new CastVoteEndpoint(handler);

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void usesAuthenticatedCitizenIdentityInsteadOfRequestData() {
        var authentication = new UsernamePasswordAuthenticationToken(CITIZEN_CUI, null,
                List.of(new SimpleGrantedAuthority("ROLE_CITIZEN")));
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        UUID electionId = UUID.randomUUID();
        CastVoteRequest request = new CastVoteRequest(List.of(
                new CastVoteRequest.VoteSelectionRequest(Position.PRESIDENCIA, CANDIDACY_ID, false)));
        CastVoteResponse expected = new CastVoteResponse(UUID.randomUUID());
        CastVoteCommand command = new CastVoteCommand(List.of(
                new CastVoteCommand.Selection(Position.PRESIDENCIA, CANDIDACY_ID, false)));
        when(handler.execute(electionId, CITIZEN_CUI, command)).thenReturn(new CastVoteResult(expected.ballotId()));

        var response = endpoint.cast(electionId, request);

        assertEquals(expected, response.getBody());
        verify(handler).execute(electionId, CITIZEN_CUI, command);
        assertFalse(List.of(CastVoteRequest.class.getRecordComponents()).stream()
                .anyMatch(component -> component.getName().equals("cui")));
        assertEquals(CITIZEN_CUI, CurrentUser.requireCitizenCui());
    }
}
