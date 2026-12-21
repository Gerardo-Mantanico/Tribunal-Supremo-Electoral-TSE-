package TSE.GT.gestion.usecases.candidacies.registercandidacy.core;

import TSE.GT.electorado.core.moduleapi.CitizenRegistry;
import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionSnapshot;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.gestion.core.moduleapi.PartyQueryApi;
import TSE.GT.gestion.core.moduleapi.PartyStatus;
import TSE.GT.gestion.core.moduleapi.PartySummary;
import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.gestion.core.moduleapi.VenueQueryApi;
import TSE.GT.gestion.domain.Candidacy;
import TSE.GT.gestion.domain.CandidacyRepository;
import TSE.GT.gestion.domain.CandidateEligibilityPolicy;
import TSE.GT.platform.files.domain.StoredFile;
import TSE.GT.platform.files.domain.StoredFileRepository;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Reglas de §5 que se validan al registrar y al reenviar una candidatura observada.
 * {@code excludedCandidacyId} es la candidatura que se corrige (null en un registro nuevo),
 * para que no choque consigo misma en las reglas de unicidad.
 */
@Component
public class CandidacyRequirements {
    private static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Guatemala");
    private final CandidacyRepository candidacies;
    private final ElectionQueryApi elections;
    private final PartyQueryApi parties;
    private final CitizenRegistry citizens;
    private final VenueQueryApi venues;
    private final StoredFileRepository files;
    private final Clock clock;
    private final CandidateEligibilityPolicy eligibility;

    public CandidacyRequirements(CandidacyRepository candidacies, ElectionQueryApi elections, PartyQueryApi parties,
                                 CitizenRegistry citizens, VenueQueryApi venues, StoredFileRepository files,
                                 Clock clock, CandidateEligibilityPolicy eligibility) {
        this.candidacies = candidacies; this.elections = elections; this.parties = parties;
        this.citizens = citizens; this.venues = venues; this.files = files; this.clock = clock;
        this.eligibility = eligibility;
    }

    /** Valida todo y devuelve la solicitud normalizada. */
    public Validated validate(UUID electionId, String representativeCui, RegisterCandidacyCommand command,
                              UUID excludedCandidacyId) {
        ElectionSnapshot election = elections.requireById(electionId);
        if (election.state() != ElectionState.CONFIGURACION) {
            throw new IllegalStateException("Candidacies can only be registered while the election is in CONFIGURACION");
        }
        if (!clock.instant().isBefore(election.candidacyDeadline())) {
            throw new IllegalStateException("The candidacy registration deadline has passed");
        }
        PartySummary party = parties.requireById(command.partyId());
        if (!party.electionId().equals(electionId)) throw new IllegalArgumentException("Party belongs to another election");
        if (party.status() != PartyStatus.APROBADO) throw new IllegalStateException("Only approved parties can register candidacies");
        if (!parties.isRepresentative(party.id(), representativeCui)) {
            throw new IllegalStateException("Only the party representative can register candidacies");
        }

        String candidateCui = command.candidateCui().trim();
        if (candidateCui.equals(representativeCui)) {
            throw new IllegalArgumentException("The party representative cannot be a candidate for the same party");
        }
        CitizenRegistry.Citizen citizen = citizens.findByCui(candidateCui)
                .orElseThrow(() -> new IllegalArgumentException("Candidate was not found in RENAP"));
        LocalDate electionDay = election.votingStart().atZone(BUSINESS_ZONE).toLocalDate();
        eligibility.check(citizen.birthDate(), citizen.enabled(), electionDay);

        String municipalityCode = command.municipalityCode() == null ? null : command.municipalityCode().trim();
        if (command.position() == Position.PRESIDENCIA) {
            if (municipalityCode != null && !municipalityCode.isBlank()) {
                throw new IllegalArgumentException("Presidential candidacy must not have a municipality");
            }
            municipalityCode = null;
            if (existsActive(electionId, excludedCandidacyId, c -> c.partyId().equals(party.id())
                    && c.position() == Position.PRESIDENCIA)) {
                throw new IllegalStateException("The party already has a presidential candidacy");
            }
        } else {
            if (municipalityCode == null || municipalityCode.isBlank()) {
                throw new IllegalArgumentException("Mayoral candidacy requires a municipality");
            }
            if (!venues.hasCenterInMunicipality(electionId, municipalityCode)) {
                throw new IllegalArgumentException("Municipality has no registered voting center for this election");
            }
            String municipality = municipalityCode;
            if (existsActive(electionId, excludedCandidacyId, c -> c.partyId().equals(party.id())
                    && c.position() == Position.ALCALDIA && municipality.equals(c.municipalityCode()))) {
                throw new IllegalStateException("The party already has a mayoral candidacy in this municipality");
            }
        }
        if (existsActive(electionId, excludedCandidacyId, c -> c.candidateCui().equals(candidateCui))) {
            throw new IllegalStateException("Candidate already has an active candidacy");
        }
        requireFile(command.photoFileId(), "PHOTO", representativeCui);
        requireFile(command.legalDocFileId(), "LEGAL_DOC", representativeCui);
        return new Validated(party.id(), candidateCui, command.candidateName().trim(), command.position(), municipalityCode);
    }

    private boolean existsActive(UUID electionId, UUID excludedId, Predicate<Candidacy> matches) {
        return candidacies.findByElection(electionId, null, null, null).stream()
                .filter(c -> c.status() != Candidacy.Status.RECHAZADO)
                .filter(c -> excludedId == null || !c.id().equals(excludedId))
                .anyMatch(matches);
    }

    private void requireFile(UUID fileId, String kind, String uploader) {
        StoredFile file = files.findById(fileId)
                .orElseThrow(() -> new IllegalArgumentException("Referenced file was not found: " + fileId));
        if (!kind.equals(file.kind())) {
            throw new IllegalArgumentException("File " + fileId + " is not of kind " + kind);
        }
        if (file.uploadedBy() != null && !file.uploadedBy().equals(uploader)) {
            throw new IllegalArgumentException("File " + fileId + " does not belong to the authenticated citizen");
        }
    }

    public record Validated(UUID partyId, String candidateCui, String candidateName, Position position,
                            String municipalityCode) {
    }
}
