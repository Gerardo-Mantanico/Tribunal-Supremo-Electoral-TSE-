package TSE.GT.gestion.usecases.parties.reviewparty.http;

import TSE.GT.gestion.usecases.parties.reviewparty.core.ReviewPartyHandler;
import TSE.GT.gestion.usecases.parties.reviewparty.core.ReviewPartyCommand;
import TSE.GT.platform.shared.security.CurrentUser;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/parties/{partyId}/reviews")
public class ReviewPartyEndpoint {
    private final ReviewPartyHandler handler;

    public ReviewPartyEndpoint(ReviewPartyHandler handler) {
        this.handler = handler;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('REVIEWER','ADMIN')")
    public ReviewPartyResponse review(@PathVariable UUID partyId, @Valid @RequestBody ReviewPartyRequest request) {
        return ReviewPartyResponse.from(handler.execute(partyId, CurrentUser.login(),
                new ReviewPartyCommand(request.status(), request.reason())));
    }
}
