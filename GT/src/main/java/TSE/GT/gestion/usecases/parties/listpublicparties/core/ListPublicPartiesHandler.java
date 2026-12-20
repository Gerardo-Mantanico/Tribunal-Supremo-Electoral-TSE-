package TSE.GT.gestion.usecases.parties.listpublicparties.core;

import TSE.GT.gestion.domain.Party;
import TSE.GT.gestion.domain.PartyRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class ListPublicPartiesHandler {
    private final PartyRepository parties;

    public ListPublicPartiesHandler(PartyRepository parties) {
        this.parties = parties;
    }

    public List<Party> execute(UUID electionId) {
        return parties.findByElection(electionId).stream()
                .filter(party -> party.status() == Party.PartyStatus.APROBADO)
                .toList();
    }
}
