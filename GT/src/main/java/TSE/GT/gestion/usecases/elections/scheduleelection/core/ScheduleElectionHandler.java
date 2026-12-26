package TSE.GT.gestion.usecases.elections.scheduleelection.core;

import TSE.GT.gestion.core.event.ElectionScheduled;
import TSE.GT.gestion.core.moduleapi.CandidacyQueryApi;
import TSE.GT.gestion.core.moduleapi.PartyQueryApi;
import TSE.GT.gestion.domain.TableOccupancy;
import TSE.GT.gestion.domain.TableOccupancyRepository;
import TSE.GT.platform.messaging.EventPublisher;
import TSE.GT.gestion.core.moduleapi.CandidacySummary;
import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.gestion.domain.Election;
import TSE.GT.gestion.domain.ElectionRepository;
import TSE.GT.gestion.core.moduleapi.VenueQueryApi;
import TSE.GT.gestion.core.moduleapi.VenueSnapshotApi;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

@Service
public class ScheduleElectionHandler {
    private final ElectionRepository elections;
    private final CandidacyQueryApi candidacies;
    private final VenueQueryApi venues;
    private final VenueSnapshotApi venueSnapshots;
    private final PartyQueryApi parties;
    private final TableOccupancyRepository occupancy;
    private final EventPublisher events;
    private final Clock clock;

    public ScheduleElectionHandler(ElectionRepository elections, CandidacyQueryApi candidacies,
                                   VenueQueryApi venues, VenueSnapshotApi venueSnapshots,
                                   PartyQueryApi parties, TableOccupancyRepository occupancy,
                                   EventPublisher events, Clock clock) {
        this.elections = elections;
        this.candidacies = candidacies;
        this.venues = venues;
        this.venueSnapshots = venueSnapshots;
        this.parties = parties;
        this.occupancy = occupancy;
        this.events = events;
        this.clock = clock;
    }

    @Transactional
    public Election execute(UUID electionId) {
        Election election = elections.findById(electionId)
                .orElseThrow(() -> new IllegalArgumentException("Election was not found"));
        Election scheduled = election.schedule(clock.instant());
        List<CandidacySummary> approved = candidacies.approvedForElection(electionId);
        if (approved.stream().noneMatch(c -> c.position() == Position.PRESIDENCIA)) {
            throw new IllegalStateException("At least one approved presidential candidacy is required");
        }
        if (venues.countCenters(electionId) < 1) {
            throw new IllegalStateException("At least one voting center is required");
        }
        if (!venues.everyCenterHasTable(electionId)) {
            throw new IllegalStateException("Every voting center must have at least one table");
        }
        for (String municipality : venues.municipalitiesWithCenters(electionId)) {
            if (!candidacies.existsApprovedForMunicipality(electionId, municipality)) {
                throw new IllegalStateException(
                        "Municipality " + municipality + " has centers but no approved mayoral candidacy");
            }
        }
        List<VenueSnapshotApi.VenueTableSnapshot> tables = venueSnapshots.snapshot(electionId);
        occupancy.initialize(tables.stream()
                .map(table -> new TableOccupancy(table.tableId(), electionId, table.centerId(), table.centerCode(),
                        table.tableCode(), table.departmentCode(), table.municipalityCode(), table.capacity(), 0))
                .toList());

        Election saved = elections.save(scheduled);
        events.publish(ElectionScheduled.TYPE, ElectionScheduled.of(saved, tables, approved, parties::requireById));
        return saved;
    }
}
