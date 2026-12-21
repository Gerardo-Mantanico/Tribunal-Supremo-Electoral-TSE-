package TSE.GT.gestion.usecases.venues.managecenters.core;

import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.gestion.domain.Center;
import TSE.GT.gestion.domain.CenterRepository;
import TSE.GT.gestion.domain.MunicipalityCoveragePolicy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class DeleteCenterHandler {
    private final CenterRepository centers;
    private final ElectionQueryApi elections;
    private final MunicipalityCoveragePolicy coverage;

    public DeleteCenterHandler(CenterRepository centers, ElectionQueryApi elections, MunicipalityCoveragePolicy coverage) {
        this.centers = centers;
        this.elections = elections;
        this.coverage = coverage;
    }

    @Transactional
    public void execute(UUID centerId) {
        Center center = centers.findById(centerId)
                .orElseThrow(() -> new NoSuchElementException("Center was not found"));
        if (elections.requireById(center.electionId()).state() != ElectionState.CONFIGURACION) {
            throw new IllegalStateException("Voting centers can only be deleted while the election is in CONFIGURACION");
        }
        coverage.requireCoverageAfterRemoving(center);
        centers.deleteById(centerId);
    }
}
