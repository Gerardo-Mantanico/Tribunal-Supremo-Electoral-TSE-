package TSE.GT.gestion.usecases.parties.listparties.core;

import TSE.GT.gestion.domain.Party;
import TSE.GT.gestion.domain.PartyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** §11: partidos en cualquier estado, filtrados por estado. El representante solo ve los propios. */
@Service
public class ListPartiesHandler {
    private final PartyRepository parties;

    public ListPartiesHandler(PartyRepository parties) {
        this.parties = parties;
    }

    @Transactional(readOnly = true)
    public List<Party> execute(UUID electionId, Party.PartyStatus status, String representativeCui) {
        return parties.findByElection(electionId).stream()
                .filter(p -> status == null || p.status() == status)
                .filter(p -> representativeCui == null || p.representativeCui().equals(representativeCui))
                .sorted(Comparator.comparing(Party::createdAt).thenComparing(Party::name))
                .toList();
    }
}
