package TSE.GT.parties.infrastructure;

import TSE.GT.parties.api.PartyQueryApi;
import TSE.GT.parties.domain.Party;
import TSE.GT.parties.domain.PartyRepository;
import org.springframework.stereotype.Component;
import java.util.UUID;

@Component
public class PartyQueryApiImpl implements PartyQueryApi {
    private final PartyRepository parties;
    public PartyQueryApiImpl(PartyRepository parties) { this.parties=parties; }
    public Party requireById(UUID id) { return parties.findById(id).orElseThrow(() -> new IllegalArgumentException("Party was not found")); }
    public boolean isRepresentative(UUID id, String cui) { return requireById(id).representativeCui().equals(cui); }
}
