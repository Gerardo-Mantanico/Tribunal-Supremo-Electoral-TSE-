package TSE.GT.venues.infrastructure;

import TSE.GT.venues.api.VenueSnapshotApi;
import TSE.GT.venues.domain.Center;
import TSE.GT.venues.domain.CenterRepository;
import TSE.GT.venues.domain.VotingTable;
import TSE.GT.venues.domain.VotingTableRepository;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class VenueSnapshotApiImpl implements VenueSnapshotApi {
    private final CenterRepository centers;
    private final VotingTableRepository tables;
    public VenueSnapshotApiImpl(CenterRepository centers, VotingTableRepository tables) { this.centers=centers; this.tables=tables; }
    public List<VenueTableSnapshot> snapshot(UUID electionId) {
        Map<UUID, Center> byId=centers.findByElectionId(electionId).stream().collect(Collectors.toMap(Center::id, Function.identity()));
        return tables.findByElectionId(electionId).stream().map(t -> snapshot(t, byId.get(t.centerId()))).toList();
    }
    private VenueTableSnapshot snapshot(VotingTable t, Center c) { return new VenueTableSnapshot(t.id(),c.id(),c.code(),t.code(),c.departmentCode(),c.municipalityCode(),t.capacity()); }
}
