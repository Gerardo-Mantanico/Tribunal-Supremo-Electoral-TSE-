package TSE.empadronamiento.usecases.getsaga.http;

import TSE.empadronamiento.domain.Cui;
import TSE.empadronamiento.platform.shared.security.CurrentUser;
import TSE.empadronamiento.usecases.getsaga.core.GetSagaHandler;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/registration-sagas/{sagaId}")
public class GetSagaEndpoint {
    private final GetSagaHandler handler;

    public GetSagaEndpoint(GetSagaHandler handler) {
        this.handler = handler;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CITIZEN','ADMIN')")
    public SagaResponse get(@PathVariable UUID sagaId) {
        return SagaResponse.from(CurrentUser.hasRole("ADMIN") ? handler.any(sagaId)
                : handler.ownedBy(new Cui(CurrentUser.requireCitizenCui()), sagaId));
    }
}
