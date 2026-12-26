package TSE.empadronamiento.usecases.listsagas.http;

import TSE.empadronamiento.domain.Cui;
import TSE.empadronamiento.domain.SagaState;
import TSE.empadronamiento.platform.shared.security.CurrentUser;
import TSE.empadronamiento.platform.shared.web.PageResponse;
import TSE.empadronamiento.usecases.getsaga.http.SagaResponse;
import TSE.empadronamiento.usecases.listsagas.core.ListSagasHandler;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** El administrador ve todas las ejecuciones; el ciudadano, únicamente las suyas. */
@RestController
@RequestMapping("/registration-sagas")
public class ListSagasEndpoint {
    private final ListSagasHandler handler;

    public ListSagasEndpoint(ListSagasHandler handler) {
        this.handler = handler;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('CITIZEN','ADMIN')")
    public PageResponse<SagaResponse> list(@RequestParam(required = false) UUID electionId,
                                           @RequestParam(required = false) String cui,
                                           @RequestParam(required = false) SagaState state,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "50") int size) {
        String citizen = CurrentUser.hasRole("ADMIN") ? cui : CurrentUser.requireCitizenCui();
        ListSagasHandler.Page result = handler.execute(new ListSagasHandler.Query(electionId,
                citizen == null ? null : new Cui(citizen), state, page, size));
        int totalPages = (int) ((result.total() + size - 1) / size);
        return new PageResponse<>(result.sagas().stream().map(SagaResponse::from).toList(), page, size,
                result.total(), totalPages);
    }
}
