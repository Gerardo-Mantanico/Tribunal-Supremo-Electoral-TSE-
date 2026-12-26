package TSE.votacion.replica.infrastructure;

import TSE.votacion.replica.core.moduleapi.RegistrationQueryApi;
import TSE.votacion.replica.domain.Voter;
import TSE.votacion.replica.domain.VoterRepository;
import TSE.votacion.replica.usecases.findvoter.core.FindVoterHandler;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

@Component
public class RegistrationQueryApiImpl implements RegistrationQueryApi {
    private final FindVoterHandler findVoter;
    private final VoterRepository voters;

    public RegistrationQueryApiImpl(FindVoterHandler findVoter, VoterRepository voters) {
        this.findVoter = findVoter;
        this.voters = voters;
    }

    @Override
    public Assignment findAssignment(String cui, UUID electionId) {
        Voter voter = findVoter.execute(electionId, cui);
        return new Assignment(voter.tableId(), voter.centerId(), voter.municipalityCode());
    }

    @Override
    public long countRegistered(UUID electionId) {
        return voters.count(electionId);
    }

    @Override
    public Map<String, Long> registeredByDepartment(UUID electionId) {
        return voters.countByDepartment(electionId);
    }

    @Override
    public Map<String, Long> registeredByMunicipality(UUID electionId) {
        return voters.countByMunicipality(electionId);
    }
}
