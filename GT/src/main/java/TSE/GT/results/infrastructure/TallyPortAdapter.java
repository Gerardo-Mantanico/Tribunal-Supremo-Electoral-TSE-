package TSE.GT.results.infrastructure;

import TSE.GT.gestion.core.port.out.TallyPort;
import TSE.GT.results.core.moduleapi.TallyApi;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

@Component
public class TallyPortAdapter implements TallyPort {
    private final TallyApi tally;

    public TallyPortAdapter(TallyApi tally) {
        this.tally = tally;
    }

    @Override
    public void tally(UUID electionId, Instant talliedAt) {
        tally.tally(electionId, talliedAt);
    }
}
