package TSE.empadronamiento.infrastructure.monolith;

import TSE.empadronamiento.platform.client.RemoteRejectionException;
import TSE.empadronamiento.platform.client.ServiceUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Un 401, 403 o 400 entre servicios es un error de configuración o de contrato, no una respuesta de negocio. */
final class MonolithErrors {
    private static final Logger log = LoggerFactory.getLogger(MonolithErrors.class);

    private MonolithErrors() {
    }

    static ServiceUnavailableException unexpected(RemoteRejectionException rejection) {
        log.error("Unexpected rejection from the monolith: status={}", rejection.status(), rejection);
        return new ServiceUnavailableException(MonolithClientConfiguration.MONOLITH,
                MonolithClientConfiguration.MONOLITH + " rechazó la solicitud interna", false, false, rejection);
    }
}
