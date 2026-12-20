package TSE.GT.gestion.infrastructure.adapters.venues;

import TSE.GT.gestion.core.moduleapi.VenueQueryApi;
import TSE.GT.gestion.domain.Center;
import TSE.GT.gestion.domain.CenterRepository;
import TSE.GT.gestion.domain.VotingTableRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class VenueQueryApiImpl implements VenueQueryApi {
    private final CenterRepository centers;
    private final VotingTableRepository tables;

    public VenueQueryApiImpl(CenterRepository centers, VotingTableRepository tables) {
        this.centers = centers;
        this.tables = tables;
    }

    @Override
    public boolean hasCenterInMunicipality(UUID electionId, String municipalityCode) {
        return centers.existsByElectionIdAndMunicipalityCode(electionId, municipalityCode);
    }

    @Override
    public List<String> municipalitiesWithCenters(UUID electionId) {
        return centers.findByElectionId(electionId).stream()
                .map(Center::municipalityCode)
                .distinct()
                .sorted()
                .toList();
    }

    @Override
    public long countCenters(UUID electionId) {
        return centers.findByElectionId(electionId).size();
    }

    @Override
    public boolean everyCenterHasTable(UUID electionId) {
        return centers.findByElectionId(electionId).stream()
                .allMatch(center -> !tables.findByCenterId(center.id()).isEmpty());
    }
}
