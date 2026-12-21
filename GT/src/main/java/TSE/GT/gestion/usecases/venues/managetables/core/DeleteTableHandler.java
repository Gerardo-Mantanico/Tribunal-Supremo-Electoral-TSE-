package TSE.GT.gestion.usecases.venues.managetables.core;

import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.domain.CenterRepository;
import TSE.GT.gestion.domain.VotingTable;
import TSE.GT.gestion.domain.VotingTableRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class DeleteTableHandler {
    private final VotingTableRepository tables;
    private final CenterRepository centers;
    private final ElectionQueryApi elections;

    public DeleteTableHandler(VotingTableRepository tables, CenterRepository centers, ElectionQueryApi elections) {
        this.tables = tables;
        this.centers = centers;
        this.elections = elections;
    }

    @Transactional
    public void execute(UUID tableId) {
        VotingTable table = tables.findById(tableId)
                .orElseThrow(() -> new NoSuchElementException("Voting table was not found"));
        UpdateTableHandler.requireConfiguration(table.centerId(), centers, elections, "deleted");
        tables.deleteById(tableId);
    }
}
