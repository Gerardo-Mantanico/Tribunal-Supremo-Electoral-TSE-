package TSE.GT.gestion.core.event;

import TSE.GT.gestion.core.moduleapi.CandidacySummary;
import TSE.GT.gestion.core.moduleapi.PartySummary;
import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.gestion.core.moduleapi.VenueSnapshotApi.VenueTableSnapshot;
import TSE.GT.gestion.domain.Election;
import TSE.GT.platform.messaging.EventType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

/** EleccionProgramada: fechas, municipios con mesas y papeleta congelada. */
public record ElectionScheduled(UUID electionId, String code, String name, Instant registrationDeadline,
                                Instant votingStart, Instant votingEnd, List<Municipality> municipalities,
                                List<BallotEntry> ballot) {
    public static final EventType TYPE = new EventType("EleccionProgramada", 1, "eleccion.programada");

    public record Municipality(String code, String departmentCode) {
    }

    public record BallotEntry(UUID candidacyId, Position position, String municipalityCode, String candidateName,
                              String partyName, String partyAcronym, UUID photoFileId) {
    }

    public static ElectionScheduled of(Election election, List<VenueTableSnapshot> tables,
                                       List<CandidacySummary> approved, Function<UUID, PartySummary> parties) {
        List<Municipality> municipalities = tables.stream()
                .map(table -> new Municipality(table.municipalityCode(), table.departmentCode())).distinct().toList();
        List<BallotEntry> ballot = approved.stream().map(candidacy -> {
            PartySummary party = parties.apply(candidacy.partyId());
            return new BallotEntry(candidacy.id(), candidacy.position(), candidacy.municipalityCode(),
                    candidacy.candidateName(), party.name(), party.acronym(), candidacy.photoFileId());
        }).toList();
        return new ElectionScheduled(election.id(), election.code(), election.name(), election.registrationDeadline(),
                election.votingStart(), election.votingEnd(), municipalities, ballot);
    }
}
