package TSE.GT.candidacies.features.registercandidacy;

import TSE.GT.candidacies.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.UUID;

@Service
public class RegisterCandidacyHandler {
    private final CandidacyRepository candidacies;
    public RegisterCandidacyHandler(CandidacyRepository candidacies) { this.candidacies = candidacies; }
    @Transactional public Candidacy execute(UUID electionId, RegisterCandidacyRequest r) {
        if (candidacies.existsActiveForCandidate(electionId,r.candidateCui().trim())) throw new IllegalStateException("Candidate already has an active candidacy");
        return candidacies.save(new Candidacy(UUID.randomUUID(),electionId,r.partyId(),r.candidateCui().trim(),r.candidateName().trim(),r.position(),r.municipalityCode(),Candidacy.Status.PENDIENTE,r.photoFileId(),r.legalDocFileId(),0, Instant.now()));
    }
}
