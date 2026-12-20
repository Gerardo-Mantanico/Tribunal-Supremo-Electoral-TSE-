package TSE.GT.results.usecases.tally.core;

import TSE.GT.gestion.core.moduleapi.CandidacyQueryApi;
import TSE.GT.gestion.core.moduleapi.CandidacySummary;
import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.gestion.core.moduleapi.PartyQueryApi;
import TSE.GT.gestion.core.moduleapi.PartySummary;
import TSE.GT.results.core.moduleapi.TallyApi;
import TSE.GT.results.domain.ElectionResult;
import TSE.GT.results.domain.ElectionResultRepository;
import TSE.GT.results.domain.PublicationStatus;
import TSE.GT.results.domain.ResultLine;
import TSE.GT.results.domain.ResultLineRepository;
import TSE.GT.gestion.core.moduleapi.VenueSnapshotApi;
import TSE.GT.voting.core.moduleapi.VotingQueryApi;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;

@Service
public class TallyHandler implements TallyApi {
    private final VotingQueryApi voting;
    private final ElectionResultRepository results;
    private final ResultLineRepository lines;
    private final CandidacyQueryApi candidacies;
    private final PartyQueryApi parties;
    private final VenueSnapshotApi venues;

    public TallyHandler(VotingQueryApi voting, ElectionResultRepository results, ResultLineRepository lines,
                        CandidacyQueryApi candidacies, PartyQueryApi parties, VenueSnapshotApi venues) {
        this.voting = voting;
        this.results = results;
        this.lines = lines;
        this.candidacies = candidacies;
        this.parties = parties;
        this.venues = venues;
    }

    @Override
    @Transactional
    public void tally(UUID electionId, Instant talliedAt) {
        List<VotingQueryApi.AcceptedBallot> accepted = voting.acceptedBallotsForElection(electionId);
        List<CandidacySummary> approved = candidacies.approvedForElection(electionId);
        Map<UUID, String[]> labels = labelsFor(approved);

        Map<String, String> departmentByMunicipality = new HashMap<>();
        venues.snapshot(electionId).forEach(v ->
                departmentByMunicipality.putIfAbsent(v.municipalityCode(), v.departmentCode()));

        Tally nationalPres = new Tally();
        Map<String, Tally> presByMunicipality = new TreeMap<>();
        Map<String, Tally> presByDepartment = new TreeMap<>();
        Map<String, Tally> alcByMunicipality = new TreeMap<>();

        for (VotingQueryApi.AcceptedBallot ballot : accepted) {
            String municipality = ballot.municipalityCode();
            String department = departmentByMunicipality.get(municipality);
            Tally muniPres = presByMunicipality.computeIfAbsent(municipality, key -> new Tally());
            Tally muniAlc = alcByMunicipality.computeIfAbsent(municipality, key -> new Tally());
            Tally deptPres = department == null ? null : presByDepartment.computeIfAbsent(department, key -> new Tally());
            nationalPres.startBallot();
            muniPres.startBallot();
            muniAlc.startBallot();
            if (deptPres != null) deptPres.startBallot();
            for (VotingQueryApi.SelectionSnapshot selection : ballot.selections()) {
                if (selection.position() == Position.PRESIDENCIA) {
                    nationalPres.record(selection);
                    muniPres.record(selection);
                    if (deptPres != null) deptPres.record(selection);
                } else if (selection.position() == Position.ALCALDIA) {
                    muniAlc.record(selection);
                }
            }
        }

        List<ResultLine> generated = new ArrayList<>();
        List<CandidacySummary> presidential = approved.stream()
                .filter(c -> c.position() == Position.PRESIDENCIA).toList();
        List<CandidacySummary> mayoral = approved.stream()
                .filter(c -> c.position() == Position.ALCALDIA).toList();

        appendScope(generated, electionId, Position.PRESIDENCIA, "NACIONAL", null,
                nationalPres, presidential, labels);
        for (Map.Entry<String, Tally> entry : presByDepartment.entrySet()) {
            appendScope(generated, electionId, Position.PRESIDENCIA, "DEPARTAMENTAL", entry.getKey(),
                    entry.getValue(), presidential, labels);
        }
        for (Map.Entry<String, Tally> entry : presByMunicipality.entrySet()) {
            appendScope(generated, electionId, Position.PRESIDENCIA, "MUNICIPAL", entry.getKey(),
                    entry.getValue(), presidential, labels);
        }

        Set<String> mayoralMunicipalities = new TreeSet<>(alcByMunicipality.keySet());
        mayoral.forEach(c -> mayoralMunicipalities.add(c.municipalityCode()));
        for (String municipality : mayoralMunicipalities) {
            Tally tally = alcByMunicipality.getOrDefault(municipality, new Tally());
            List<CandidacySummary> scoped = mayoral.stream()
                    .filter(c -> municipality.equals(c.municipalityCode())).toList();
            appendScope(generated, electionId, Position.ALCALDIA, "MUNICIPAL", municipality,
                    tally, scoped, labels);
        }

        results.save(new ElectionResult(electionId, PublicationStatus.SIN_PUBLICAR, talliedAt, null, null));
        lines.replaceForElection(electionId, generated);
    }

    private Map<UUID, String[]> labelsFor(List<CandidacySummary> approved) {
        Map<UUID, String[]> labels = new HashMap<>();
        for (CandidacySummary candidacy : approved) {
            PartySummary party = parties.requireById(candidacy.partyId());
            String partyLabel = party.acronym() + " - " + party.name();
            if (partyLabel.length() > 110) partyLabel = partyLabel.substring(0, 110);
            labels.put(candidacy.id(), new String[]{candidacy.candidateName(), partyLabel});
        }
        return labels;
    }

    private void appendScope(List<ResultLine> out, UUID electionId, Position position, String scope,
                             String scopeCode, Tally tally, List<CandidacySummary> scopedCandidacies,
                             Map<UUID, String[]> labels) {
        int total = tally.totalBallots();
        for (CandidacySummary candidacy : scopedCandidacies) {
            int votes = tally.votesFor(candidacy.id());
            String[] label = labels.get(candidacy.id());
            out.add(new ResultLine(UUID.randomUUID(), electionId, position, scope, scopeCode, candidacy.id(),
                    label[0], label[1], votes, total, percentage(votes, total)));
        }
        out.add(new ResultLine(UUID.randomUUID(), electionId, position, scope, scopeCode, null,
                "VOTO EN BLANCO", null, tally.blank(), total, percentage(tally.blank(), total)));
    }

    private static BigDecimal percentage(int votes, int total) {
        if (total == 0) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        return BigDecimal.valueOf(votes).multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
    }

    private static final class Tally {
        private final Map<UUID, Integer> votes = new HashMap<>();
        private int blank;
        private int totalBallots;

        void startBallot() {
            totalBallots++;
        }

        void record(VotingQueryApi.SelectionSnapshot selection) {
            if (selection.blank()) blank++;
            else votes.merge(selection.candidacyId(), 1, Integer::sum);
        }

        int votesFor(UUID candidacyId) {
            return votes.getOrDefault(candidacyId, 0);
        }

        int blank() {
            return blank;
        }

        int totalBallots() {
            return totalBallots;
        }
    }
}
