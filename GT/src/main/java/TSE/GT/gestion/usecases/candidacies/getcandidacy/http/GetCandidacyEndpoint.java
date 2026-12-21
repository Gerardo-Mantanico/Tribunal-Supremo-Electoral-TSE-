package TSE.GT.gestion.usecases.candidacies.getcandidacy.http;

import TSE.GT.gestion.domain.Candidacy;
import TSE.GT.gestion.usecases.candidacies.getcandidacy.core.GetCandidacyHandler;
import TSE.GT.gestion.usecases.candidacies.getcandidacy.core.GetCandidacyHandler.CandidacyDetail;
import TSE.GT.gestion.usecases.parties.getparty.http.StaffOrRepresentative;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/candidacies/{candidacyId}")
public class GetCandidacyEndpoint {
    private final GetCandidacyHandler handler;

    public GetCandidacyEndpoint(GetCandidacyHandler handler) {
        this.handler = handler;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('REVIEWER','ADMIN','CITIZEN')")
    public CandidacyDetail get(@PathVariable UUID candidacyId) {
        return handler.execute(candidacyId, StaffOrRepresentative.representativeCui());
    }
}
