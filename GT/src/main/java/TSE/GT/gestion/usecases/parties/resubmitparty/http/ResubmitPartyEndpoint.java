package TSE.GT.gestion.usecases.parties.resubmitparty.http;

import TSE.GT.gestion.domain.Party;
import TSE.GT.gestion.usecases.parties.registerparty.core.RegisterPartyCommand;
import TSE.GT.gestion.usecases.parties.registerparty.http.RegisterPartyRequest;
import TSE.GT.gestion.usecases.parties.resubmitparty.core.ResubmitPartyHandler;
import TSE.GT.platform.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/parties/{partyId}")
public class ResubmitPartyEndpoint {
    private final ResubmitPartyHandler handler;

    public ResubmitPartyEndpoint(ResubmitPartyHandler handler) {
        this.handler = handler;
    }

    @PutMapping
    @PreAuthorize("hasRole('CITIZEN')")
    public Party resubmit(@PathVariable UUID partyId, @Valid @RequestBody RegisterPartyRequest request) {
        return handler.execute(partyId, CurrentUser.requireCitizenCui(),
                new RegisterPartyCommand(request.name(), request.acronym(), request.phone(),
                        request.logoFileId(), request.documentFileId()));
    }
}
