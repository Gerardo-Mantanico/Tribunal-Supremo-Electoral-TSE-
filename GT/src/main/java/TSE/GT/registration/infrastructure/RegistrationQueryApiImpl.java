package TSE.GT.registration.infrastructure;

import TSE.GT.registration.api.RegistrationQueryApi;
import TSE.GT.registration.domain.VoterRegistrationRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class RegistrationQueryApiImpl implements RegistrationQueryApi {
    private final VoterRegistrationRepository registrations;
    public RegistrationQueryApiImpl(VoterRegistrationRepository registrations) { this.registrations = registrations; }
    @Override
    public Assignment findAssignment(String cui, UUID electionId) {
        return registrations.findByCitizenAndElection(cui, electionId)
                .map(value -> new Assignment(value.tableId(), value.centerId(), value.municipalityCode()))
                .orElseThrow(() -> new IllegalArgumentException("Voter registration was not found"));
    }
}
