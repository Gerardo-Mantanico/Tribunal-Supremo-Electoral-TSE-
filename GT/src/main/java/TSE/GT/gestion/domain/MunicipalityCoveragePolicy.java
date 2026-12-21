package TSE.GT.gestion.domain;

import TSE.GT.gestion.core.moduleapi.Position;

import java.util.UUID;

/**
 * Regla §3: no se puede eliminar un centro ni cambiar su municipio si deja sin centros
 * a un municipio con candidaturas a alcaldía activas (no RECHAZADO).
 */
public class MunicipalityCoveragePolicy {
    private final CenterRepository centers;
    private final CandidacyRepository candidacies;

    public MunicipalityCoveragePolicy(CenterRepository centers, CandidacyRepository candidacies) {
        this.centers = centers;
        this.candidacies = candidacies;
    }

    public void requireCoverageAfterRemoving(Center center) {
        long remaining = centers.findByElectionId(center.electionId()).stream()
                .filter(other -> !other.id().equals(center.id()))
                .filter(other -> other.municipalityCode().equals(center.municipalityCode()))
                .count();
        if (remaining == 0 && hasActiveMayoralCandidacies(center.electionId(), center.municipalityCode())) {
            throw new IllegalStateException("The municipality " + center.municipalityCode()
                    + " would be left without centers while it has active mayoral candidacies");
        }
    }

    private boolean hasActiveMayoralCandidacies(UUID electionId, String municipalityCode) {
        return candidacies.findByElection(electionId, null, Position.ALCALDIA, municipalityCode).stream()
                .anyMatch(candidacy -> candidacy.status() != Candidacy.Status.RECHAZADO);
    }
}
