package TSE.GT.gestion.usecases.venues.occupancyreport.core;

import java.util.UUID;

public record OccupancyReportQuery(UUID electionId, String level, String departmentCode,
                                   String municipalityCode, UUID centerId, boolean onlyAvailable) {
}
