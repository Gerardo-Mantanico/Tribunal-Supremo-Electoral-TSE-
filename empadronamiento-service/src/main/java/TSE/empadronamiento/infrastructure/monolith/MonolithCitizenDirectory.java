package TSE.empadronamiento.infrastructure.monolith;

import TSE.empadronamiento.core.port.out.CitizenDirectory;
import TSE.empadronamiento.domain.Cui;
import TSE.empadronamiento.platform.client.RemoteRejectionException;
import TSE.empadronamiento.platform.client.ResilientCaller;
import org.springframework.web.client.RestClient;

import java.util.Optional;

class MonolithCitizenDirectory implements CitizenDirectory {
    private final RestClient client;
    private final ResilientCaller caller;

    MonolithCitizenDirectory(RestClient client, ResilientCaller caller) {
        this.client = client;
        this.caller = caller;
    }

    @Override
    public Optional<Citizen> find(Cui cui) {
        try {
            return Optional.ofNullable(caller.call(() ->
                    client.get().uri("/internal/citizens/{cui}", cui.value()).retrieve().body(Citizen.class)));
        } catch (RemoteRejectionException rejection) {
            if (rejection.status() == 404) {
                return Optional.empty();
            }
            throw MonolithErrors.unexpected(rejection);
        }
    }
}
