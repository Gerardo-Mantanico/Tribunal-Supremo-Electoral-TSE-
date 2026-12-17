package TSE.GT.venues.api;

import java.util.UUID;

public interface VenueQueryApi {
    boolean hasCenterInMunicipality(UUID electionId, String municipalityCode);
}
