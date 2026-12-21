package TSE.GT.gestion.usecases.venues.managetables.core;

import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.gestion.domain.Center;
import TSE.GT.gestion.domain.CenterRepository;
import TSE.GT.gestion.domain.VotingTable;
import TSE.GT.gestion.domain.VotingTableRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class UpdateTableHandler {
    private final VotingTableRepository tables;
    private final CenterRepository centers;
    private final ElectionQueryApi elections;

    public UpdateTableHandler(VotingTableRepository tables, CenterRepository centers, ElectionQueryApi elections) {
        this.tables = tables;
        this.centers = centers;
        this.elections = elections;
    }

    @Transactional
    public VotingTable execute(UUID tableId, CreateTableCommand command) {
        VotingTable current = tables.findById(tableId)
                .orElseThrow(() -> new NoSuchElementException("Voting table was not found"));
        requireConfiguration(current.centerId(), centers, elections, "modified");
        String code = command.code().trim();
        tables.findByCenterIdAndCode(current.centerId(), code)
                .filter(other -> !other.id().equals(tableId))
                .ifPresent(other -> { throw new IllegalStateException("Table code already exists"); });
        return tables.save(new VotingTable(tableId, current.centerId(), code, command.capacity()));
    }

    static void requireConfiguration(UUID centerId, CenterRepository centers, ElectionQueryApi elections, String action) {
        Center center = centers.findById(centerId)
                .orElseThrow(() -> new NoSuchElementException("Center was not found"));
        if (elections.requireById(center.electionId()).state() != ElectionState.CONFIGURACION) {
            throw new IllegalStateException("Voting tables can only be " + action + " while the election is in CONFIGURACION");
        }
    }
}
