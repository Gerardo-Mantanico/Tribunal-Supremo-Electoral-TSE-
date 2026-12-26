package TSE.empadronamiento.usecases.getmyregistration.core;

import TSE.empadronamiento.core.port.out.VoterRegistrationRepository;
import TSE.empadronamiento.domain.Cui;
import TSE.empadronamiento.domain.VoterRegistration;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class GetMyRegistrationHandler {
    private final VoterRegistrationRepository registrations;

    public GetMyRegistrationHandler(VoterRegistrationRepository registrations) {
        this.registrations = registrations;
    }

    public VoterRegistration execute(UUID electionId, Cui citizen) {
        return registrations.find(electionId, citizen)
                .orElseThrow(() -> new IllegalArgumentException("Citizen is not registered for this election"));
    }
}
