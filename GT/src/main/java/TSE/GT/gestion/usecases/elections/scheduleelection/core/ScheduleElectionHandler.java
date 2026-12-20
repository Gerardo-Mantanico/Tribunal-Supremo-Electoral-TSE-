package TSE.GT.gestion.usecases.elections.scheduleelection.core;

import TSE.GT.gestion.core.moduleapi.CandidacyQueryApi;
import TSE.GT.gestion.core.moduleapi.CandidacySummary;
import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.gestion.domain.Election;
import TSE.GT.gestion.domain.ElectionRepository;
import TSE.GT.electorado.core.moduleapi.RegistrationSetupApi;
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
    private final RegistrationSetupApi registrationSetup;
    private final Clock clock;

    public ScheduleElectionHandler(ElectionRepository elections, CandidacyQueryApi candidacies,
                                   VenueQueryApi venues, VenueSnapshotApi venueSnapshots,
                                   RegistrationSetupApi registrationSetup, Clock clock) {
        this.elections = elections;
        this.candidacies = candidacies;
        this.venues = venues;
        this.venueSnapshots = venueSnapshots;
        this.registrationSetup = registrationSetup;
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
        List<RegistrationSetupApi.TableSlotSnapshot> slots = venueSnapshots.snapshot(electionId).stream()
                .map(v -> new RegistrationSetupApi.TableSlotSnapshot(v.tableId(), v.centerId(), v.centerCode(),
                        v.tableCode(), v.departmentCode(), v.municipalityCode(), v.capacity()))
                .toList();
        registrationSetup.initialize(electionId, slots);

        return elections.save(scheduled);
    }
}
