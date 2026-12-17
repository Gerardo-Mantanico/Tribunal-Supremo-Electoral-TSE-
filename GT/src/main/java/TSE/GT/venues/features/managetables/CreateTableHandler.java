package TSE.GT.venues.features.managetables;
import TSE.GT.venues.domain.VotingTable;
import TSE.GT.venues.domain.VotingTableRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

@Service
public class CreateTableHandler {
    private final VotingTableRepository tables;
    public CreateTableHandler(VotingTableRepository tables) { this.tables=tables; }
    @Transactional public VotingTable execute(UUID centerId,CreateTableRequest r) {
        if (tables.findByCenterIdAndCode(centerId,r.code().trim()).isPresent()) throw new IllegalStateException("Table code already exists");
        return tables.save(new VotingTable(UUID.randomUUID(),centerId,r.code().trim(),r.capacity()));
    }
}
