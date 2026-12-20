package TSE.GT.gestion.usecases.venues.managetables.core;

import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionSnapshot;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.gestion.domain.Center;
import TSE.GT.gestion.domain.CenterRepository;
import TSE.GT.gestion.domain.VotingTable;
import TSE.GT.gestion.domain.VotingTableRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class CreateTableHandler {
    private final VotingTableRepository tables;
    private final CenterRepository centers;
    private final ElectionQueryApi elections;

    public CreateTableHandler(VotingTableRepository tables, CenterRepository centers, ElectionQueryApi elections) {
        this.tables = tables;
        this.centers = centers;
        this.elections = elections;
    }

    @Transactional
    public VotingTable execute(UUID centerId, CreateTableCommand command) {
        Center center = centers.findById(centerId)
                .orElseThrow(() -> new IllegalArgumentException("Center was not found"));
        ElectionSnapshot election = elections.requireById(center.electionId());
        if (election.state() != ElectionState.CONFIGURACION) {
            throw new IllegalStateException("Voting tables can only be created while the election is in CONFIGURACION");
        }
        if (tables.findByCenterIdAndCode(centerId, command.code().trim()).isPresent()) {
            throw new IllegalStateException("Table code already exists");
        }
        return tables.save(new VotingTable(UUID.randomUUID(), centerId, command.code().trim(), command.capacity()));
    }
}
