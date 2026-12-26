package TSE.votacion.replica.infrastructure.registration;

import TSE.votacion.platform.client.RemoteRejectionException;
import TSE.votacion.platform.client.ResilientCaller;
import TSE.votacion.platform.client.ServiceUnavailableException;
import TSE.votacion.replica.core.port.out.RegistrationSource;
import TSE.votacion.replica.domain.Voter;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Consulta el padrón de empadronamiento cuando el evento del ciudadano aún no llegó. */
class HttpRegistrationSource implements RegistrationSource {
    private final String service;
    private final RestClient client;
    private final ResilientCaller caller;

    HttpRegistrationSource(String service, RestClient client, ResilientCaller caller) {
        this.service = service;
        this.client = client;
        this.caller = caller;
    }

    @Override
    public Optional<Voter> find(UUID electionId, String citizenCui) {
        try {
            RegistrationResponse found = caller.call(() -> client.get()
                    .uri("/internal/elections/{election}/registrations/{cui}", electionId, citizenCui)
                    .retrieve().body(RegistrationResponse.class));
            if (found == null || !electionId.equals(found.electionId()) || !citizenCui.equals(found.citizenCui())) {
                throw new ServiceUnavailableException(service, service + " devolvió una respuesta no válida",
                        false, false, null);
            }
            return Optional.of(new Voter(found.electionId(), found.citizenCui(), found.tableId(), found.centerId(),
                    found.departmentCode(), found.municipalityCode(), found.registeredAt()));
        } catch (RemoteRejectionException rejection) {
            if (rejection.status() == 404) {
                return Optional.empty();
            }
            throw new ServiceUnavailableException(service, service + " rechazó la consulta del padrón",
                    false, false, rejection);
        }
    }

    record RegistrationResponse(UUID electionId, String citizenCui, UUID tableId, UUID centerId,
                                String departmentCode, String municipalityCode, Instant registeredAt) {
    }
}
