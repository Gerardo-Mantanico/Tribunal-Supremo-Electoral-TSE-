package TSE.GT.elections.features.createelection;

import TSE.GT.elections.domain.Election;
import TSE.GT.elections.domain.ElectionRepository;
import TSE.GT.elections.domain.ElectionState;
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
    public CreateElectionResponse execute(CreateElectionRequest request) {
        if (elections.findByCode(request.code()).isPresent()) {
            throw new IllegalStateException("Election code already exists");
        }

        Election election = new Election(
                UUID.randomUUID(), request.code(), request.name(), request.partyDeadline(),
                request.candidacyDeadline(), request.registrationDeadline(), request.votingStart(),
                request.votingEnd(), ElectionState.CONFIGURACION, 0
        );
        return CreateElectionResponse.from(elections.save(election));
    }
}
