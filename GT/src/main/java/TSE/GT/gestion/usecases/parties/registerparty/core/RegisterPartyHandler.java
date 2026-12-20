package TSE.GT.gestion.usecases.parties.registerparty.core;

import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionSnapshot;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.platform.files.domain.StoredFile;
import TSE.GT.platform.files.domain.StoredFileRepository;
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
    private final StoredFileRepository files;
    private final Clock clock;

    public RegisterPartyHandler(PartyRepository parties, ElectionQueryApi elections,
                                StoredFileRepository files, Clock clock) {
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
        requireFile(command.logoFileId(), "LOGO", representativeCui);
        requireFile(command.documentFileId(), "PARTY_DOC", representativeCui);

        if (parties.existsActiveByName(electionId, command.name())
                || parties.existsActiveByAcronym(electionId, command.acronym())
                || parties.existsActiveByRepresentative(electionId, representativeCui)) {
            throw new IllegalStateException("Party name, acronym, or representative already exists");
        }
        return parties.save(new Party(UUID.randomUUID(), electionId, command.name().trim(), command.acronym().trim(),
                command.phone(), command.logoFileId(), command.documentFileId(), representativeCui.trim(),
                Party.PartyStatus.PENDIENTE, 0, Instant.now(clock)));
    }

    private void requireFile(UUID fileId, String kind, String owner) {
        StoredFile file = files.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException("Referenced file was not found: " + fileId));
        if (!kind.equals(file.kind())) {
            throw new IllegalArgumentException("File " + fileId + " is not of kind " + kind);
        }
        if (file.uploadedBy() != null && !file.uploadedBy().equals(owner)) {
            throw new IllegalArgumentException("File " + fileId + " does not belong to the authenticated citizen");
        }
    }
}
