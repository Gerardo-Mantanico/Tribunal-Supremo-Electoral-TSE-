package TSE.GT.gestion.usecases.venues.managecenters.core;

public record CreateCenterCommand(
        String code,
        String name,
        String address,
        String departmentCode,
        String municipalityCode
) {
}
