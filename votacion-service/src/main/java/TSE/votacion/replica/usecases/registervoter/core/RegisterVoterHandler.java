package TSE.votacion.replica.usecases.registervoter.core;

import TSE.votacion.replica.domain.Voter;
import TSE.votacion.replica.domain.VoterRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegisterVoterHandler {
    private final VoterRepository voters;

    public RegisterVoterHandler(VoterRepository voters) {
        this.voters = voters;
    }

    @Transactional
    public void execute(Voter voter) {
        voters.addIfAbsent(voter);
    }
}
