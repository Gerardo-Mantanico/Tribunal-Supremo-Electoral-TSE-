package TSE.votacion.results.usecases.tally.core;

import TSE.votacion.replica.core.moduleapi.BallotApi;
import TSE.votacion.replica.core.moduleapi.BallotApi.BallotEntry;
import TSE.votacion.replica.core.moduleapi.Position;
import TSE.votacion.replica.core.moduleapi.TerritoryApi;
import TSE.votacion.results.core.moduleapi.TallyApi;
import TSE.votacion.results.domain.ElectionResult;
import TSE.votacion.results.domain.ElectionResultRepository;
import TSE.votacion.results.domain.ResultLine;
import TSE.votacion.results.domain.ResultLineRepository;
import TSE.votacion.voting.core.moduleapi.VotingQueryApi;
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
    private final BallotApi ballot;
    private final TerritoryApi territory;

    public TallyHandler(VotingQueryApi voting, ElectionResultRepository results, ResultLineRepository lines,
                        BallotApi ballot, TerritoryApi territory) {
        this.voting = voting;
        this.results = results;
        this.lines = lines;
        this.ballot = ballot;
        this.territory = territory;
    }

    @Override
    @Transactional
    public void tally(UUID electionId, Instant talliedAt) {
        List<VotingQueryApi.AcceptedBallot> accepted = voting.acceptedBallotsForElection(electionId);
        List<BallotEntry> approved = ballot.allEntries(electionId);
        Map<UUID, String[]> labels = labelsFor(approved);

        Map<String, String> departmentByMunicipality = territory.departmentByMunicipality(electionId);

        Tally nationalPres = new Tally();
        Map<String, Tally> presByMunicipality = new TreeMap<>();
        Map<String, Tally> presByDepartment = new TreeMap<>();
        Map<String, Tally> alcByMunicipality = new TreeMap<>();

        for (VotingQueryApi.AcceptedBallot vote : accepted) {
            String municipality = vote.municipalityCode();
            String department = departmentByMunicipality.get(municipality);
            Tally muniPres = presByMunicipality.computeIfAbsent(municipality, key -> new Tally());
            Tally muniAlc = alcByMunicipality.computeIfAbsent(municipality, key -> new Tally());
            Tally deptPres = department == null ? null : presByDepartment.computeIfAbsent(department, key -> new Tally());
            nationalPres.startBallot();
            muniPres.startBallot();
            muniAlc.startBallot();
            if (deptPres != null) deptPres.startBallot();
            for (VotingQueryApi.SelectionSnapshot selection : vote.selections()) {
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
        List<BallotEntry> presidential = approved.stream()
                .filter(c -> c.position() == Position.PRESIDENCIA).toList();
        List<BallotEntry> mayoral = approved.stream()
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
            List<BallotEntry> scoped = mayoral.stream()
                    .filter(c -> municipality.equals(c.municipalityCode())).toList();
            appendScope(generated, electionId, Position.ALCALDIA, "MUNICIPAL", municipality,
                    tally, scoped, labels);
        }

        results.save(ElectionResult.tallied(electionId, talliedAt));
        lines.replaceForElection(electionId, generated);
    }

    private Map<UUID, String[]> labelsFor(List<BallotEntry> approved) {
        Map<UUID, String[]> labels = new HashMap<>();
        for (BallotEntry candidacy : approved) {
            String partyLabel = candidacy.partyAcronym() + " - " + candidacy.partyName();
            if (partyLabel.length() > 110) partyLabel = partyLabel.substring(0, 110);
            labels.put(candidacy.candidacyId(), new String[]{candidacy.candidateName(), partyLabel});
        }
        return labels;
    }

    private void appendScope(List<ResultLine> out, UUID electionId, Position position, String scope,
                             String scopeCode, Tally tally, List<BallotEntry> scopedCandidacies,
                             Map<UUID, String[]> labels) {
        int total = tally.totalBallots();
        for (BallotEntry candidacy : scopedCandidacies) {
            int votes = tally.votesFor(candidacy.candidacyId());
            String[] label = labels.get(candidacy.candidacyId());
            out.add(new ResultLine(UUID.randomUUID(), electionId, position, scope, scopeCode, candidacy.candidacyId(),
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
