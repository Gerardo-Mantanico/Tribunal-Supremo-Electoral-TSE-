package TSE.votacion.voting.domain;

import TSE.votacion.replica.core.moduleapi.Position;

import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Papeleta en blanco que corresponde a un municipio; decide si las marcas del elector son válidas. */
public final class BallotPaper {
    private final UUID electionId;
    private final String municipalityCode;
    private final Map<Position, Set<UUID>> options = new EnumMap<>(Position.class);

    public BallotPaper(UUID electionId, String municipalityCode, List<Option> options) {
        if (options.isEmpty()) {
            throw new IllegalStateException("There is no ballot for the voter's municipality");
        }
        this.electionId = electionId;
        this.municipalityCode = municipalityCode;
        options.forEach(option -> this.options.computeIfAbsent(option.position(), key -> new HashSet<>())
                .add(option.candidacyId()));
    }

    /** Exige exactamente una marca, válida o en blanco, por cada cargo en disputa. */
    public Ballot cast(List<Selection> selections) {
        Ballot ballot = new Ballot(UUID.randomUUID(), electionId, municipalityCode, selections);
        if (selections.size() != options.size()) {
            throw new IllegalArgumentException("One selection is required per position");
        }
        for (Selection selection : selections) {
            Set<UUID> candidacies = options.get(selection.position());
            if (candidacies == null || (!selection.blank() && !candidacies.contains(selection.candidacyId()))) {
                throw new IllegalArgumentException("The selection is not on the voter's ballot");
            }
        }
        return ballot;
    }

    public record Option(Position position, UUID candidacyId) {
    }
}
