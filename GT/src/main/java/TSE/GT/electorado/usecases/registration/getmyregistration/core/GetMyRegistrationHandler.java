package TSE.GT.electorado.usecases.registration.getmyregistration.core;

import TSE.GT.electorado.core.port.out.VoterRegistrationRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class GetMyRegistrationHandler {
    private final VoterRegistrationRepository registrations;

    public GetMyRegistrationHandler(VoterRegistrationRepository registrations) {
        this.registrations = registrations;
    }

    public GetMyRegistrationResult execute(GetMyRegistrationQuery query) {
        return registrations.findByCitizenAndElection(query.citizenCui(), query.electionId())
                .map(GetMyRegistrationResult::from)
                .orElseThrow(() -> new IllegalArgumentException("Citizen is not registered for this election"));
    }
}
