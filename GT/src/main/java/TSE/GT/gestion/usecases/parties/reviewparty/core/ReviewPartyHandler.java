package TSE.GT.gestion.usecases.parties.reviewparty.core;

import TSE.GT.electorado.core.moduleapi.IdentityQueryApi;
import TSE.GT.gestion.core.event.ReviewResolved;
import TSE.GT.platform.messaging.EventPublisher;
import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionState;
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
    private final ElectionQueryApi elections;
    private final IdentityQueryApi identities;
    private final EventPublisher events;
    private final Clock clock;

    public ReviewPartyHandler(PartyRepository parties, PartyReviewRepository reviews,
                              ElectionQueryApi elections, IdentityQueryApi identities, EventPublisher events, Clock clock) {
        this.parties = parties; this.reviews = reviews; this.elections = elections; this.identities = identities;
        this.events = events; this.clock = clock;
    }

    @Transactional
    public Party execute(UUID partyId, String actor, ReviewPartyCommand command) {
        Party party = parties.findById(partyId)
                .orElseThrow(() -> new IllegalArgumentException("Party was not found"));
        if (elections.requireById(party.electionId()).state() != ElectionState.CONFIGURACION) {
            throw new IllegalStateException("Parties can only be reviewed while the election is in CONFIGURACION");
        }
        String reason = command.reason() == null ? null : command.reason().trim();
        if (reason != null && reason.isEmpty()) reason = null;

        Party updated = party.review(command.status(), reason);
        Party saved = parties.save(updated);
        reviews.save(new PartyReview(UUID.randomUUID(), party.id(), party.status(), command.status(), reason,
                actor, Instant.now(clock)));

        String recipient = identities.findByCui(party.representativeCui())
                .map(IdentityQueryApi.CitizenAccount::email)
                .orElseThrow(() -> new IllegalStateException("Representative email was not found"));
        events.publish(ReviewResolved.TYPE, new ReviewResolved(ReviewResolved.Process.PARTIDO, party.id(),
                party.electionId(), party.name(), party.status().name(), command.status().name(), reason,
                recipient));
        return saved;
    }
}
