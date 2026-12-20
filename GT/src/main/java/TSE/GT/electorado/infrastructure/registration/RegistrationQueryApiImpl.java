package TSE.GT.electorado.infrastructure.registration;

import TSE.GT.electorado.core.moduleapi.RegistrationQueryApi;
import TSE.GT.electorado.core.port.out.VoterRegistrationRepository;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
public class RegistrationQueryApiImpl implements RegistrationQueryApi {
    private final VoterRegistrationRepository registrations;

    public RegistrationQueryApiImpl(VoterRegistrationRepository registrations) {
        this.registrations = registrations;
    }

    @Override
    public Assignment findAssignment(String cui, UUID electionId) {
        return registrations.findByCitizenAndElection(cui, electionId)
                .map(value -> new Assignment(value.tableId(), value.centerId(), value.municipalityCode()))
                .orElseThrow(() -> new IllegalArgumentException("Voter registration was not found"));
    }

    @Override
    public long countRegistered(UUID electionId) {
        return registrations.countByElection(electionId);
    }

    @Override
    public Map<String, Long> registeredByDepartment(UUID electionId) {
        return registrations.countByDepartment(electionId);
    }

    @Override
    public Map<String, Long> registeredByMunicipality(UUID electionId) {
        return registrations.countByMunicipality(electionId);
    }
}
