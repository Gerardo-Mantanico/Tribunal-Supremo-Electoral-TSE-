package TSE.GT.gestion.usecases.venues.managecenters.http;

import TSE.GT.gestion.domain.Center;

import java.util.UUID;

public record CreateCenterResponse(
        UUID id, UUID electionId, String code, String name, String address, String departmentCode,
        String municipalityCode
) {
    public static CreateCenterResponse from(Center center) {
        return new CreateCenterResponse(
                center.id(), center.electionId(), center.code(), center.name(), center.address(),
                center.departmentCode(), center.municipalityCode());
    }
}
