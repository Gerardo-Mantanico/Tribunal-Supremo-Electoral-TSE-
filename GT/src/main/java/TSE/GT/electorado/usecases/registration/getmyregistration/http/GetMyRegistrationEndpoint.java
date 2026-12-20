package TSE.GT.electorado.usecases.registration.getmyregistration.http;

import TSE.GT.electorado.usecases.registration.getmyregistration.core.GetMyRegistrationHandler;
import TSE.GT.electorado.usecases.registration.getmyregistration.core.GetMyRegistrationQuery;
import TSE.GT.electorado.usecases.registration.getmyregistration.core.GetMyRegistrationResult;
import TSE.GT.platform.shared.security.CurrentUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}/registration")
public class GetMyRegistrationEndpoint {
    private final GetMyRegistrationHandler handler;

    public GetMyRegistrationEndpoint(GetMyRegistrationHandler handler) {
        this.handler = handler;
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('CITIZEN')")
    public GetMyRegistrationResult mine(@PathVariable UUID electionId) {
        return handler.execute(new GetMyRegistrationQuery(CurrentUser.requireCitizenCui(), electionId));
    }
}
