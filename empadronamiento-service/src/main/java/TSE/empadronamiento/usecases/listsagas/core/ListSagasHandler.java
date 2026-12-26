package TSE.empadronamiento.usecases.listsagas.core;

import TSE.empadronamiento.core.port.out.SagaRepository;
import TSE.empadronamiento.domain.Cui;
import TSE.empadronamiento.domain.RegistrationSaga;
import TSE.empadronamiento.domain.SagaState;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class ListSagasHandler {
    private static final int MAX_SIZE = 200;

    private final SagaRepository sagas;

    public ListSagasHandler(SagaRepository sagas) {
        this.sagas = sagas;
    }

    public Page execute(Query query) {
        if (query.page() < 0 || query.size() < 1 || query.size() > MAX_SIZE) {
            throw new IllegalArgumentException("page must be zero or positive and size between 1 and " + MAX_SIZE);
        }
        return new Page(sagas.search(query.electionId(), query.citizen(), query.state(), query.page(), query.size()),
                sagas.count(query.electionId(), query.citizen(), query.state()));
    }

    /** Los filtros nulos no se aplican. */
    public record Query(UUID electionId, Cui citizen, SagaState state, int page, int size) {
    }

    public record Page(List<RegistrationSaga> sagas, long total) {
    }
}
