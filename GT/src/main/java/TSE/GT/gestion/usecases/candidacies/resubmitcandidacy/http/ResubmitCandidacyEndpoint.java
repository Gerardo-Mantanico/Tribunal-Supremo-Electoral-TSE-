package TSE.GT.gestion.usecases.candidacies.resubmitcandidacy.http;

import TSE.GT.gestion.usecases.candidacies.resubmitcandidacy.core.ResubmitCandidacyCommand;
import TSE.GT.gestion.usecases.candidacies.resubmitcandidacy.core.ResubmitCandidacyHandler;
import TSE.GT.platform.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/candidacies/{candidacyId}")
public class ResubmitCandidacyEndpoint {
    private final ResubmitCandidacyHandler handler;

    public ResubmitCandidacyEndpoint(ResubmitCandidacyHandler handler) {
        this.handler = handler;
    }

    @PutMapping
    @PreAuthorize("hasRole('CITIZEN')")
    public ResubmitCandidacyResponse resubmit(@PathVariable UUID candidacyId, @Valid @RequestBody ResubmitCandidacyRequest request) {
        return ResubmitCandidacyResponse.from(handler.execute(candidacyId, CurrentUser.requireCitizenCui(), new ResubmitCandidacyCommand(
                request.candidateCui(), request.candidateName(), request.position(), request.municipalityCode(),
                request.photoFileId(), request.legalDocFileId())));
    }
}
