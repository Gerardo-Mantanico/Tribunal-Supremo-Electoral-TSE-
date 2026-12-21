package TSE.GT.gestion.usecases.candidacies.reviewcandidacy.core;

import TSE.GT.gestion.domain.Candidacy;
import TSE.GT.gestion.domain.CandidacyRepository;
import TSE.GT.gestion.domain.CandidacyReview;
import TSE.GT.gestion.domain.CandidacyReviewRepository;
import TSE.GT.electorado.core.moduleapi.IdentityQueryApi;
import TSE.GT.platform.notifications.api.NotificationApi;
import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.gestion.core.moduleapi.PartyQueryApi;
import TSE.GT.gestion.core.moduleapi.PartySummary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class ReviewCandidacyHandler {
    private final CandidacyRepository candidacies;
    private final CandidacyReviewRepository reviews;
    private final ElectionQueryApi elections;
    private final PartyQueryApi parties;
    private final IdentityQueryApi identities;
    private final NotificationApi notifications;
    private final Clock clock;

    public ReviewCandidacyHandler(CandidacyRepository candidacies, CandidacyReviewRepository reviews,
                                  ElectionQueryApi elections, PartyQueryApi parties, IdentityQueryApi identities,
                                  NotificationApi notifications, Clock clock) {
        this.candidacies = candidacies; this.reviews = reviews; this.elections = elections; this.parties = parties;
        this.identities = identities; this.notifications = notifications; this.clock = clock;
    }

    @Transactional
    public Candidacy execute(UUID candidacyId, String actor, ReviewCandidacyCommand command) {
        Candidacy candidacy = candidacies.findById(candidacyId)
                .orElseThrow(() -> new IllegalArgumentException("Candidacy was not found"));
        if (elections.requireById(candidacy.electionId()).state() != ElectionState.CONFIGURACION) {
            throw new IllegalStateException("Candidacies can only be reviewed while the election is in CONFIGURACION");
        }
        String reason = command.reason() == null ? null : command.reason().trim();
        if (reason != null && reason.isEmpty()) reason = null;

        Candidacy updated = candidacy.review(command.status(), reason);
        Candidacy saved = candidacies.save(updated);
        reviews.save(new CandidacyReview(UUID.randomUUID(), candidacy.id(), candidacy.status(), command.status(),
                reason, actor, Instant.now(clock)));

        PartySummary party = parties.requireById(candidacy.partyId());
        String recipient = identities.findByCui(party.representativeCui())
                .map(IdentityQueryApi.CitizenAccount::email)
                .orElseThrow(() -> new IllegalStateException("Representative email was not found"));
        notifications.notify(new NotificationApi.NotificationCommand(recipient, "CANDIDATURA",
                "Resultado de revisión de candidatura de " + candidacy.candidateName(),
                "La candidatura de " + candidacy.candidateName() + " cambió de " + candidacy.status()
                        + " a " + command.status() + (reason == null ? "." : ". Motivo: " + reason),
                reason));
        return saved;
    }
}
