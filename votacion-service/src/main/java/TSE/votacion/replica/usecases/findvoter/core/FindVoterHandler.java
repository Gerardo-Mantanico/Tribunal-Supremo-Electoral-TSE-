package TSE.votacion.replica.usecases.findvoter.core;

import TSE.votacion.replica.core.port.out.RegistrationSource;
import TSE.votacion.replica.domain.Voter;
import TSE.votacion.replica.domain.VoterRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Busca al empadronado en la copia local. Si su evento todavía no llegó, lo pide a empadronamiento y repara la
 * copia, para que un retraso de mensajería no le impida votar. No abre transacción: la llamada remota puede tardar.
 */
@Service
public class FindVoterHandler {
    private final VoterRepository voters;
    private final RegistrationSource source;

    public FindVoterHandler(VoterRepository voters, RegistrationSource source) {
        this.voters = voters;
        this.source = source;
    }

    public Voter execute(UUID electionId, String citizenCui) {
        return voters.find(electionId, citizenCui).orElseGet(() -> repair(electionId, citizenCui));
    }

    private Voter repair(UUID electionId, String citizenCui) {
        Voter voter = source.find(electionId, citizenCui)
                .orElseThrow(() -> new IllegalArgumentException("Voter registration was not found"));
        voters.addIfAbsent(voter);
        return voter;
    }
}
