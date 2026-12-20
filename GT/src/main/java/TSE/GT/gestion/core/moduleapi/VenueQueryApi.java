package TSE.GT.gestion.core.moduleapi;

import java.util.List;
import java.util.UUID;

public interface VenueQueryApi {
    boolean hasCenterInMunicipality(UUID electionId, String municipalityCode);

    List<String> municipalitiesWithCenters(UUID electionId);

    long countCenters(UUID electionId);

    boolean everyCenterHasTable(UUID electionId);
}
