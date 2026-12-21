package TSE.GT.gestion.usecases.parties.getparty.http;

import TSE.GT.gestion.domain.Party;
import TSE.GT.gestion.usecases.parties.getparty.core.GetPartyHandler;
import TSE.GT.gestion.usecases.parties.getparty.core.GetPartyHandler.PartyDetail;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/parties/{partyId}")
public class GetPartyEndpoint {
    private final GetPartyHandler handler;

    public GetPartyEndpoint(GetPartyHandler handler) {
        this.handler = handler;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('REVIEWER','ADMIN','CITIZEN')")
    public PartyDetail get(@PathVariable UUID partyId) {
        return handler.execute(partyId, StaffOrRepresentative.representativeCui());
    }
}
