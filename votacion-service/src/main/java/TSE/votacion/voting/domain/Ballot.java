package TSE.votacion.voting.domain;

import TSE.votacion.replica.core.moduleapi.Position;

import java.util.EnumSet;
import java.util.List;
import java.util.UUID;

/**
 * Papeleta depositada: anónima por construcción. Solo guarda el municipio, necesario para el escrutinio; no lleva
 * ciudadano, mesa ni hora.
 */
public record Ballot(UUID id, UUID electionId, String municipalityCode, List<Selection> selections) {
    public Ballot {
        if (selections == null || selections.isEmpty()) {
            throw new IllegalArgumentException("A ballot requires selections");
        }
        selections = List.copyOf(selections);
        EnumSet<Position> marked = EnumSet.noneOf(Position.class);
        for (Selection selection : selections) {
            if (!marked.add(selection.position())) {
                throw new IllegalArgumentException("Only one selection is allowed per position");
            }
        }
    }
}
