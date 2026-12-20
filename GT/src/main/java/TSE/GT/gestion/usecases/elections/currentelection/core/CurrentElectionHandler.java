package TSE.GT.gestion.usecases.elections.currentelection.core;

import TSE.GT.gestion.domain.Election;
import TSE.GT.gestion.domain.ElectionRepository;
import org.springframework.stereotype.Service;

import java.util.NoSuchElementException;

@Service
public class CurrentElectionHandler {
    private final ElectionRepository elections;

    public CurrentElectionHandler(ElectionRepository elections) {
        this.elections = elections;
    }

    public Election execute() {
        return elections.findCurrentNonPublished()
                .orElseThrow(() -> new NoSuchElementException("There is no active election"));
    }
}
