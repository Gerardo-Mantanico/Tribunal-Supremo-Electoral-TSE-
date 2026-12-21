package TSE.GT.gestion.usecases.candidacies.resubmitcandidacy.core;

import TSE.GT.gestion.domain.Candidacy;
import TSE.GT.gestion.domain.CandidacyRepository;
import TSE.GT.gestion.domain.CandidacyReview;
import TSE.GT.gestion.domain.CandidacyReviewRepository;
import TSE.GT.gestion.usecases.candidacies.registercandidacy.core.CandidacyRequirements;
import TSE.GT.gestion.usecases.candidacies.registercandidacy.core.RegisterCandidacyCommand;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.NoSuchElementException;
import java.util.UUID;

/**
 * Transición OBSERVADO → PENDIENTE (§4, §5): el representante corrige la candidatura dentro del plazo
 * de inscripción de candidaturas. No puede cambiar la elección ni el partido; se revalidan todas las reglas.
 */
@Service
public class ResubmitCandidacyHandler {
    private final CandidacyRepository candidacies;
    private final CandidacyReviewRepository reviews;
    private final CandidacyRequirements requirements;
    private final Clock clock;

    public ResubmitCandidacyHandler(CandidacyRepository candidacies, CandidacyReviewRepository reviews,
                                    CandidacyRequirements requirements, Clock clock) {
        this.candidacies = candidacies;
        this.reviews = reviews;
        this.requirements = requirements;
        this.clock = clock;
    }

    @Transactional
    public Candidacy execute(UUID candidacyId, String representativeCui, ResubmitCandidacyCommand command) {
        Candidacy current = candidacies.findById(candidacyId)
                .orElseThrow(() -> new NoSuchElementException("Candidacy was not found"));
        if (current.status() != Candidacy.Status.OBSERVADO) {
            throw new IllegalStateException("Only observed candidacies can be corrected and resubmitted");
        }
        RegisterCandidacyCommand asRegistration = new RegisterCandidacyCommand(current.partyId(),
                command.candidateCui(), command.candidateName(), command.position(), command.municipalityCode(),
                command.photoFileId(), command.legalDocFileId());
        CandidacyRequirements.Validated valid = requirements.validate(current.electionId(), representativeCui,
                asRegistration, candidacyId);

        Candidacy saved = candidacies.save(current.resubmit(valid.candidateCui(), valid.candidateName(),
                valid.position(), valid.municipalityCode(), command.photoFileId(), command.legalDocFileId()));
        reviews.save(new CandidacyReview(UUID.randomUUID(), candidacyId, current.status(), saved.status(),
                null, representativeCui, Instant.now(clock)));
        return saved;
    }
}
