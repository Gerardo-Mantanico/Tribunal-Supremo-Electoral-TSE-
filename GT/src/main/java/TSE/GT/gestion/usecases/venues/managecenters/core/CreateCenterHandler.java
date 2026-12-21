package TSE.GT.gestion.usecases.venues.managecenters.core;

import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionSnapshot;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.gestion.domain.Center;
import TSE.GT.gestion.domain.CenterRepository;
import TSE.GT.electorado.core.moduleapi.TerritoryQueryApi;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class CreateCenterHandler {
    private final CenterRepository centers;
    private final ElectionQueryApi elections;

    private final TerritoryQueryApi territories;

    public CreateCenterHandler(CenterRepository centers, ElectionQueryApi elections, TerritoryQueryApi territories) {
        this.centers = centers;
        this.elections = elections;
        this.territories = territories;
    }

    @Transactional
    public Center execute(UUID electionId, CreateCenterCommand command) {
        ElectionSnapshot election = elections.requireById(electionId);
        if (election.state() != ElectionState.CONFIGURACION) {
            throw new IllegalStateException("Voting centers can only be created while the election is in CONFIGURACION");
        }
        requireRenapTerritory(territories, command.departmentCode().trim(), command.municipalityCode().trim());
        if (centers.findByElectionIdAndCode(electionId, command.code().trim()).isPresent()) {
            throw new IllegalStateException("Center code already exists");
        }
        return centers.save(new Center(UUID.randomUUID(), electionId, command.code().trim(), command.name().trim(),
                command.address().trim(), command.departmentCode().trim(), command.municipalityCode().trim()));
    }

    /** §3: departamento y municipio deben ser códigos de RENAP y el municipio pertenecer al departamento. */
    static void requireRenapTerritory(TerritoryQueryApi territories, String departmentCode, String municipalityCode) {
        if (!territories.municipalityBelongsToDepartment(municipalityCode, departmentCode)) {
            throw new IllegalArgumentException("Municipality " + municipalityCode
                    + " does not exist in RENAP or does not belong to department " + departmentCode);
        }
    }
}
