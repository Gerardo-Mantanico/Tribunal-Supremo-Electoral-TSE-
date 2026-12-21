package TSE.GT.gestion.usecases.parties.resubmitparty.core;

import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionSnapshot;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.gestion.domain.Party;
import TSE.GT.gestion.domain.PartyRepository;
import TSE.GT.gestion.domain.PartyReview;
import TSE.GT.gestion.domain.PartyReviewRepository;
import TSE.GT.gestion.usecases.parties.registerparty.core.RegisterPartyCommand;
import TSE.GT.platform.files.api.FileReferenceApi;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.UUID;

/**
 * Transición OBSERVADO → PENDIENTE (§4): el representante corrige la solicitud dentro del plazo de
 * inscripción de partidos y se vuelven a validar todas sus reglas. La elección no se puede cambiar.
 */
@Service
public class ResubmitPartyHandler {
    private final PartyRepository parties;
    private final PartyReviewRepository reviews;
    private final ElectionQueryApi elections;
    private final FileReferenceApi files;
    private final Clock clock;

    public ResubmitPartyHandler(PartyRepository parties, PartyReviewRepository reviews, ElectionQueryApi elections,
                                FileReferenceApi files, Clock clock) {
        this.parties = parties;
        this.reviews = reviews;
        this.elections = elections;
        this.files = files;
        this.clock = clock;
    }

    @Transactional
    public Party execute(UUID partyId, String representativeCui, RegisterPartyCommand command) {
        Party party = parties.findById(partyId)
                .orElseThrow(() -> new NoSuchElementException("Party was not found"));
        if (!party.representativeCui().equals(representativeCui)) {
            throw new AccessDeniedException("Only the party representative can correct this request");
        }
        ElectionSnapshot election = elections.requireById(party.electionId());
        if (election.state() != ElectionState.CONFIGURACION) {
            throw new IllegalStateException("Parties can only be corrected while the election is in CONFIGURACION");
        }
        if (!clock.instant().isBefore(election.partyDeadline())) {
            throw new IllegalStateException("The party registration deadline has passed");
        }
        files.requireOwned(command.logoFileId(), "LOGO", representativeCui);
        files.requireOwned(command.documentFileId(), "PARTY_DOC", representativeCui);

        String name = normalize(command.name());
        String acronym = normalize(command.acronym());
        boolean duplicated = parties.findByElection(party.electionId()).stream()
                .filter(other -> !other.id().equals(partyId))
                .filter(other -> other.status() != Party.PartyStatus.RECHAZADO)
                .anyMatch(other -> normalize(other.name()).equals(name) || normalize(other.acronym()).equals(acronym));
        if (duplicated) {
            throw new IllegalStateException("Party name or acronym already exists");
        }

        Party saved = parties.save(party.resubmit(command.name(), command.acronym(), command.phone(),
                command.logoFileId(), command.documentFileId()));
        reviews.save(new PartyReview(UUID.randomUUID(), partyId, party.status(), saved.status(),
                null, representativeCui, Instant.now(clock)));
        return saved;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
