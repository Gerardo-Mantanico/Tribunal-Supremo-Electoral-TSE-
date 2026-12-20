package TSE.GT.gestion.infrastructure.adapters.elections;

import TSE.GT.electorado.core.moduleapi.ElectionRegistrationPort;
import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionSnapshot;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class ElectionRegistrationPortAdapter implements ElectionRegistrationPort {
    private final ElectionQueryApi elections;

    public ElectionRegistrationPortAdapter(ElectionQueryApi elections) {
        this.elections = elections;
    }

    @Override
    public RegistrationContext requireRegistrationContext(UUID electionId) {
        ElectionSnapshot election = elections.requireById(electionId);
        return new RegistrationContext(
                election.state() == ElectionState.PROGRAMADA,
                election.registrationDeadline(),
                election.votingStart());
    }
}
