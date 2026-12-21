package TSE.GT.gestion.usecases.candidacies.resubmitcandidacy.http;

import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.gestion.domain.Candidacy;
import TSE.GT.gestion.usecases.candidacies.resubmitcandidacy.core.ResubmitCandidacyCommand;
import TSE.GT.gestion.usecases.candidacies.resubmitcandidacy.core.ResubmitCandidacyHandler;
import TSE.GT.platform.shared.security.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
    public Candidacy resubmit(@PathVariable UUID candidacyId, @Valid @RequestBody Request request) {
        return handler.execute(candidacyId, CurrentUser.requireCitizenCui(), new ResubmitCandidacyCommand(
                request.candidateCui(), request.candidateName(), request.position(), request.municipalityCode(),
                request.photoFileId(), request.legalDocFileId()));
    }

    public record Request(@NotBlank @Size(max = 13) String candidateCui,
                          @NotBlank @Size(max = 160) String candidateName,
                          @NotNull Position position,
                          @Size(max = 6) String municipalityCode,
                          @NotNull UUID photoFileId,
                          @NotNull UUID legalDocFileId) {
    }
}
