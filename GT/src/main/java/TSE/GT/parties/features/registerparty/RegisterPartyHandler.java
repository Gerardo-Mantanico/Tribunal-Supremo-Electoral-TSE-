package TSE.GT.parties.features.registerparty;
import TSE.GT.parties.domain.Party;
import TSE.GT.parties.domain.PartyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.UUID;

@Service
public class RegisterPartyHandler {
    private final PartyRepository parties;
    public RegisterPartyHandler(PartyRepository parties) { this.parties=parties; }
    @Transactional public Party execute(UUID electionId,RegisterPartyRequest r) {
        if (parties.existsActiveByName(electionId,r.name()) || parties.existsActiveByAcronym(electionId,r.acronym()) || parties.existsActiveByRepresentative(electionId,r.representativeCui())) throw new IllegalStateException("Party name, acronym, or representative already exists");
        return parties.save(new Party(UUID.randomUUID(),electionId,r.name().trim(),r.acronym().trim(),r.phone(),r.logoFileId(),r.documentFileId(),r.representativeCui().trim(),Party.PartyStatus.PENDIENTE,0,Instant.now()));
    }
}
