package TSE.GT.gestion.usecases.parties.registerparty.core;

import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionSnapshot;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.platform.files.api.FileReferenceApi;
import TSE.GT.gestion.domain.Party;
import TSE.GT.gestion.domain.PartyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Service
public class RegisterPartyHandler {
    private final PartyRepository parties;
    private final ElectionQueryApi elections;
    private final FileReferenceApi files;
    private final Clock clock;

    public RegisterPartyHandler(PartyRepository parties, ElectionQueryApi elections,
                                FileReferenceApi files, Clock clock) {
        this.parties = parties;
        this.elections = elections;
        this.files = files;
        this.clock = clock;
    }

    @Transactional
    public Party execute(UUID electionId, String representativeCui, RegisterPartyCommand command) {
        ElectionSnapshot election = elections.requireById(electionId);
        if (election.state() != ElectionState.CONFIGURACION) {
            throw new IllegalStateException("Parties can only be registered while the election is in CONFIGURACION");
        }
        if (!clock.instant().isBefore(election.partyDeadline())) {
            throw new IllegalStateException("The party registration deadline has passed");
        }
        files.requireOwned(command.logoFileId(), "LOGO", representativeCui);
        files.requireOwned(command.documentFileId(), "PARTY_DOC", representativeCui);

        if (parties.existsActiveByName(electionId, command.name())
                || parties.existsActiveByAcronym(electionId, command.acronym())
                || parties.existsActiveByRepresentative(electionId, representativeCui)) {
            throw new IllegalStateException("Party name, acronym, or representative already exists");
        }
        return parties.save(new Party(UUID.randomUUID(), electionId, command.name().trim(), command.acronym().trim(),
                command.phone(), command.logoFileId(), command.documentFileId(), representativeCui.trim(),
                Party.PartyStatus.PENDIENTE, 0, Instant.now(clock)));
    }
}
