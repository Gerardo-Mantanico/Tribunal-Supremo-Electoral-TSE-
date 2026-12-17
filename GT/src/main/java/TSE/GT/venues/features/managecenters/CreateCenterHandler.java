package TSE.GT.venues.features.managecenters;
import TSE.GT.venues.domain.Center;
import TSE.GT.venues.domain.CenterRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

@Service
public class CreateCenterHandler {
    private final CenterRepository centers;
    public CreateCenterHandler(CenterRepository centers) { this.centers=centers; }
    @Transactional public Center execute(UUID electionId, CreateCenterRequest r) {
        if (centers.findByElectionIdAndCode(electionId,r.code().trim()).isPresent()) throw new IllegalStateException("Center code already exists");
        return centers.save(new Center(UUID.randomUUID(),electionId,r.code().trim(),r.name().trim(),r.address().trim(),r.departmentCode().trim(),r.municipalityCode().trim()));
    }
}
