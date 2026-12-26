package TSE.empadronamiento.usecases.getmyregistration.http;

import TSE.empadronamiento.domain.Cui;
import TSE.empadronamiento.platform.shared.security.CurrentUser;
import TSE.empadronamiento.usecases.getmyregistration.core.GetMyRegistrationHandler;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
    public GetMyRegistrationResponse mine(@PathVariable UUID electionId) {
        return GetMyRegistrationResponse.from(
                handler.execute(electionId, new Cui(CurrentUser.requireCitizenCui())));
    }
}
