package TSE.GT.gestion.usecases.candidacies.registercandidacy.core;

import TSE.GT.gestion.domain.Candidacy;
import TSE.GT.gestion.domain.CandidacyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class RegisterCandidacyHandler {
    private final CandidacyRepository candidacies;
    private final CandidacyRequirements requirements;
    private final Clock clock;

    public RegisterCandidacyHandler(CandidacyRepository candidacies, CandidacyRequirements requirements, Clock clock) {
        this.candidacies = candidacies;
        this.requirements = requirements;
        this.clock = clock;
    }

    @Transactional
    public Candidacy execute(UUID electionId, String representativeCui, RegisterCandidacyCommand command) {
        CandidacyRequirements.Validated valid = requirements.validate(electionId, representativeCui, command, null);
        return candidacies.save(new Candidacy(UUID.randomUUID(), electionId, valid.partyId(), valid.candidateCui(),
                valid.candidateName(), valid.position(), valid.municipalityCode(), Candidacy.Status.PENDIENTE,
                command.photoFileId(), command.legalDocFileId(), 0, Instant.now(clock)));
    }
}
