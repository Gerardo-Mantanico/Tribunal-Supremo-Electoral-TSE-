package TSE.GT.gestion.usecases.elections.updateelectiondates.core;

import TSE.GT.gestion.domain.Election;
import TSE.GT.gestion.domain.ElectionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class UpdateElectionDatesHandler {
    private final ElectionRepository elections;

    public UpdateElectionDatesHandler(ElectionRepository elections) {
        this.elections = elections;
    }

    @Transactional
    public Election execute(UUID electionId, UpdateElectionDatesCommand command) {
        Election election = elections.findById(electionId)
                .orElseThrow(() -> new IllegalArgumentException("Election was not found"));
        Election updated = election.updateDates(command.partyDeadline(), command.candidacyDeadline(),
                command.registrationDeadline(), command.votingStart(), command.votingEnd());
        return elections.save(updated);
    }
}
