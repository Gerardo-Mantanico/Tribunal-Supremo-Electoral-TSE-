package TSE.GT.gestion.usecases.venues.managecenters.core;

import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.gestion.domain.Center;
import TSE.GT.gestion.domain.CenterRepository;
import TSE.GT.gestion.domain.MunicipalityCoveragePolicy;
import TSE.GT.electorado.core.moduleapi.TerritoryQueryApi;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;
import java.util.UUID;

@Service
public class UpdateCenterHandler {
    private final CenterRepository centers;
    private final ElectionQueryApi elections;
    private final MunicipalityCoveragePolicy coverage;

    private final TerritoryQueryApi territories;

    public UpdateCenterHandler(CenterRepository centers, ElectionQueryApi elections, MunicipalityCoveragePolicy coverage,
                               TerritoryQueryApi territories) {
        this.centers = centers;
        this.elections = elections;
        this.coverage = coverage;
        this.territories = territories;
    }

    @Transactional
    public Center execute(UUID centerId, CreateCenterCommand command) {
        Center current = centers.findById(centerId)
                .orElseThrow(() -> new NoSuchElementException("Center was not found"));
        if (elections.requireById(current.electionId()).state() != ElectionState.CONFIGURACION) {
            throw new IllegalStateException("Voting centers can only be modified while the election is in CONFIGURACION");
        }
        String code = command.code().trim();
        centers.findByElectionIdAndCode(current.electionId(), code)
                .filter(other -> !other.id().equals(centerId))
                .ifPresent(other -> { throw new IllegalStateException("Center code already exists"); });
        String municipality = command.municipalityCode().trim();
        CreateCenterHandler.requireRenapTerritory(territories, command.departmentCode().trim(), municipality);
        if (!municipality.equals(current.municipalityCode())) {
            coverage.requireCoverageAfterRemoving(current);
        }
        return centers.save(new Center(centerId, current.electionId(), code, command.name().trim(),
                command.address().trim(), command.departmentCode().trim(), municipality));
    }
}
