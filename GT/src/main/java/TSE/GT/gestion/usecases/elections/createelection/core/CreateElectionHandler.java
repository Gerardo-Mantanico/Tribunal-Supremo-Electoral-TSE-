package TSE.GT.gestion.usecases.elections.createelection.core;

import TSE.GT.gestion.domain.Election;
import TSE.GT.gestion.domain.ElectionRepository;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class CreateElectionHandler {
    private final ElectionRepository elections;

    public CreateElectionHandler(ElectionRepository elections) {
        this.elections = elections;
    }

    @Transactional
    public Election execute(CreateElectionCommand command) {
        if (elections.findByCode(command.code()).isPresent()) {
            throw new IllegalStateException("Election code already exists");
        }

        Election election = new Election(
                UUID.randomUUID(), command.code(), command.name(), command.partyDeadline(),
                command.candidacyDeadline(), command.registrationDeadline(), command.votingStart(),
                command.votingEnd(), ElectionState.CONFIGURACION, 0
        );
        return elections.save(election);
    }
}
