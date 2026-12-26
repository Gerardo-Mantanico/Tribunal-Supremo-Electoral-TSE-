package TSE.votacion.replica.domain;

import TSE.votacion.replica.core.moduleapi.BallotApi.BallotEntry;

import java.util.List;
import java.util.Map;

/** Lo que queda fijado al programar la elección: municipios (con su departamento) y candidaturas aprobadas. */
public record ElectionCatalog(Map<String, String> departmentByMunicipality, List<BallotEntry> ballot) {
    public ElectionCatalog {
        departmentByMunicipality = Map.copyOf(departmentByMunicipality);
        ballot = List.copyOf(ballot);
        if (departmentByMunicipality.isEmpty() || ballot.isEmpty()) {
            throw new IllegalArgumentException("A scheduled election requires municipalities and candidacies");
        }
    }
}
