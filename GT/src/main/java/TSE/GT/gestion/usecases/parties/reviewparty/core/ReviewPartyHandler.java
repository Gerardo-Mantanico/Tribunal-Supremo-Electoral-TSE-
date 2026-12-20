package TSE.GT.gestion.usecases.parties.reviewparty.core;

import TSE.GT.electorado.core.moduleapi.IdentityQueryApi;
import TSE.GT.platform.notifications.api.NotificationApi;
import TSE.GT.gestion.domain.Party;
import TSE.GT.gestion.domain.PartyRepository;
import TSE.GT.gestion.domain.PartyReview;
import TSE.GT.gestion.domain.PartyReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class ReviewPartyHandler {
    private final PartyRepository parties;
    private final PartyReviewRepository reviews;
    private final IdentityQueryApi identities;
    private final NotificationApi notifications;
    private final Clock clock;

    public ReviewPartyHandler(PartyRepository parties, PartyReviewRepository reviews,
                              IdentityQueryApi identities, NotificationApi notifications, Clock clock) {
        this.parties = parties; this.reviews = reviews; this.identities = identities;
        this.notifications = notifications; this.clock = clock;
    }

    @Transactional
    public Party execute(UUID partyId, String actor, ReviewPartyCommand command) {
        Party party = parties.findById(partyId)
                .orElseThrow(() -> new IllegalArgumentException("Party was not found"));
        String reason = command.reason() == null ? null : command.reason().trim();
        if (reason != null && reason.isEmpty()) reason = null;

        Party updated = party.review(command.status(), reason);
        Party saved = parties.save(updated);
        reviews.save(new PartyReview(UUID.randomUUID(), party.id(), party.status(), command.status(), reason,
                actor, Instant.now(clock)));

        String recipient = identities.findByCui(party.representativeCui())
                .map(IdentityQueryApi.CitizenAccount::email)
                .orElseThrow(() -> new IllegalStateException("Representative email was not found"));
        notifications.notify(new NotificationApi.NotificationCommand(recipient, "PARTIDO",
                "Resultado de revisión de partido " + party.name(),
                "El partido " + party.name() + " cambió de " + party.status() + " a " + command.status()
                        + (reason == null ? "." : ". Motivo: " + reason),
                reason));
        return saved;
    }
}
