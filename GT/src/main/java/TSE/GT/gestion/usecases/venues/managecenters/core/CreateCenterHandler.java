package TSE.GT.gestion.usecases.venues.managecenters.core;

import TSE.GT.gestion.core.moduleapi.ElectionQueryApi;
import TSE.GT.gestion.core.moduleapi.ElectionSnapshot;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.gestion.domain.Center;
import TSE.GT.gestion.domain.CenterRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class CreateCenterHandler {
    private final CenterRepository centers;
    private final ElectionQueryApi elections;

    public CreateCenterHandler(CenterRepository centers, ElectionQueryApi elections) {
        this.centers = centers;
        this.elections = elections;
    }

    @Transactional
    public Center execute(UUID electionId, CreateCenterCommand command) {
        ElectionSnapshot election = elections.requireById(electionId);
        if (election.state() != ElectionState.CONFIGURACION) {
            throw new IllegalStateException("Voting centers can only be created while the election is in CONFIGURACION");
        }
        if (centers.findByElectionIdAndCode(electionId, command.code().trim()).isPresent()) {
            throw new IllegalStateException("Center code already exists");
        }
        return centers.save(new Center(UUID.randomUUID(), electionId, command.code().trim(), command.name().trim(),
                command.address().trim(), command.departmentCode().trim(), command.municipalityCode().trim()));
    }
}
