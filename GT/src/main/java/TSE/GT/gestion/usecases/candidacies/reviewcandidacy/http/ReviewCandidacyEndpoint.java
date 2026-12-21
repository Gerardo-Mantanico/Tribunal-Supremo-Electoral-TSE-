package TSE.GT.gestion.usecases.candidacies.reviewcandidacy.http;

import TSE.GT.gestion.usecases.candidacies.reviewcandidacy.core.ReviewCandidacyHandler;
import TSE.GT.gestion.usecases.candidacies.reviewcandidacy.core.ReviewCandidacyCommand;
import TSE.GT.platform.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/candidacies/{candidacyId}/reviews")
public class ReviewCandidacyEndpoint {
    private final ReviewCandidacyHandler handler;

    public ReviewCandidacyEndpoint(ReviewCandidacyHandler handler) {
        this.handler = handler;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('REVIEWER','ADMIN')")
    public ReviewCandidacyResponse review(@PathVariable UUID candidacyId, @Valid @RequestBody ReviewCandidacyRequest request) {
        return ReviewCandidacyResponse.from(handler.execute(candidacyId, CurrentUser.login(),
                new ReviewCandidacyCommand(request.status(), request.reason())));
    }
}
