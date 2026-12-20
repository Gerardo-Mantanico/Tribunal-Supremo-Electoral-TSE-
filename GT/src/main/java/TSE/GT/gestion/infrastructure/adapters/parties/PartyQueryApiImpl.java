package TSE.GT.gestion.infrastructure.adapters.parties;

import TSE.GT.gestion.core.moduleapi.PartyQueryApi;
import TSE.GT.gestion.core.moduleapi.PartyStatus;
import TSE.GT.gestion.core.moduleapi.PartySummary;
import TSE.GT.gestion.domain.Party;
import TSE.GT.gestion.domain.PartyRepository;
import org.springframework.stereotype.Component;
import java.util.UUID;

@Component
public class PartyQueryApiImpl implements PartyQueryApi {
    private final PartyRepository parties;
    public PartyQueryApiImpl(PartyRepository parties) { this.parties=parties; }
    public PartySummary requireById(UUID id) {
        Party party = parties.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Party was not found"));
        return new PartySummary(party.id(), party.electionId(), party.name(), party.acronym(),
                party.representativeCui(), PartyStatus.valueOf(party.status().name()));
    }
    public boolean isRepresentative(UUID id, String cui) { return requireById(id).representativeCui().equals(cui); }

    @Override
    public boolean isApprovedLogo(UUID fileId) {
        return parties.isApprovedLogo(fileId);
    }
}
