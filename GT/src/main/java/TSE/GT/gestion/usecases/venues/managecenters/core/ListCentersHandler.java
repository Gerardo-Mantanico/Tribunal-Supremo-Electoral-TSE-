package TSE.GT.gestion.usecases.venues.managecenters.core;

import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.domain.Center;
import TSE.GT.gestion.domain.CenterRepository;
import TSE.GT.gestion.domain.VotingTable;
import TSE.GT.gestion.domain.VotingTableRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class ListCentersHandler {
    private final CenterRepository centers;
    private final VotingTableRepository tables;
    private final ElectionQueryApi elections;

    public ListCentersHandler(CenterRepository centers, VotingTableRepository tables, ElectionQueryApi elections) {
        this.centers = centers;
        this.tables = tables;
        this.elections = elections;
    }

    @Transactional(readOnly = true)
    public List<CenterView> execute(UUID electionId, String departmentCode, String municipalityCode) {
        elections.requireById(electionId);
        return centers.findByElectionId(electionId).stream()
                .filter(c -> departmentCode == null || c.departmentCode().equals(departmentCode))
                .filter(c -> municipalityCode == null || c.municipalityCode().equals(municipalityCode))
                .sorted(Comparator.comparing(Center::code))
                .map(c -> {
                    List<VotingTable> centerTables = tables.findByCenterId(c.id()).stream()
                            .sorted(Comparator.comparing(VotingTable::code)).toList();
                    int capacity = centerTables.stream().mapToInt(VotingTable::capacity).sum();
                    return new CenterView(c, capacity, centerTables);
                })
                .toList();
    }

    /** La capacidad del centro es la suma de sus mesas (§3). */
    public record CenterView(Center center, int capacity, List<VotingTable> tables) {
    }
}
