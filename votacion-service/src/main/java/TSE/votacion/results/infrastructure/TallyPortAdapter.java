package TSE.votacion.results.infrastructure;

import TSE.votacion.replica.core.port.out.TallyPort;
import TSE.votacion.results.core.moduleapi.TallyApi;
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
