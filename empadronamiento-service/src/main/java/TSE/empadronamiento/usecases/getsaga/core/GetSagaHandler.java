package TSE.empadronamiento.usecases.getsaga.core;

import TSE.empadronamiento.core.port.out.SagaRepository;
import TSE.empadronamiento.domain.Cui;
import TSE.empadronamiento.domain.RegistrationSaga;
import org.springframework.stereotype.Service;

import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class GetSagaHandler {
    private final SagaRepository sagas;

    public GetSagaHandler(SagaRepository sagas) {
        this.sagas = sagas;
    }

    public RegistrationSaga any(UUID id) {
        return sagas.findById(id).orElseThrow(GetSagaHandler::notFound);
    }

    /** Una ejecución ajena se responde igual que una inexistente. */
    public RegistrationSaga ownedBy(Cui citizen, UUID id) {
        return sagas.findById(id).filter(saga -> saga.belongsTo(citizen)).orElseThrow(GetSagaHandler::notFound);
    }

    private static NoSuchElementException notFound() {
        return new NoSuchElementException("Registration saga was not found");
    }
}
