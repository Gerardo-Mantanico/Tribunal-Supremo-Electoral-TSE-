package TSE.GT.venues.infrastructure;

import TSE.GT.venues.api.VenueQueryApi;
import TSE.GT.venues.domain.CenterRepository;
import org.springframework.stereotype.Component;
import java.util.UUID;

@Component
public class VenueQueryApiImpl implements VenueQueryApi {
    private final CenterRepository centers;
    public VenueQueryApiImpl(CenterRepository centers) { this.centers=centers; }
    public boolean hasCenterInMunicipality(UUID electionId, String municipalityCode) { return centers.existsByElectionIdAndMunicipalityCode(electionId, municipalityCode); }
}
