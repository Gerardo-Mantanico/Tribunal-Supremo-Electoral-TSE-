package TSE.empadronamiento.usecases.findregistration.core;

import TSE.empadronamiento.core.port.out.VoterRegistrationRepository;
import TSE.empadronamiento.domain.Cui;
import TSE.empadronamiento.domain.VoterRegistration;
import org.springframework.stereotype.Service;

import java.util.NoSuchElementException;
import java.util.UUID;

/** Consulta del padrón para votación, cuando su copia local todavía no recibió el evento del ciudadano. */
@Service
public class FindRegistrationHandler {
    private final VoterRegistrationRepository registrations;

    public FindRegistrationHandler(VoterRegistrationRepository registrations) {
        this.registrations = registrations;
    }

    public VoterRegistration execute(UUID electionId, Cui citizen) {
        return registrations.find(electionId, citizen)
                .orElseThrow(() -> new NoSuchElementException("Citizen is not registered for this election"));
    }
}
