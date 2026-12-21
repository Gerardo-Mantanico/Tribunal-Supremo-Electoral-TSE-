package TSE.GT.electorado.usecases.territory.listcatalogs.http;

import TSE.GT.electorado.domain.Municipality;

public record MunicipalityResponse(
        String code, String name, String departmentCode
) {
    public static MunicipalityResponse from(Municipality municipality) {
        return new MunicipalityResponse(
                municipality.code(), municipality.name(), municipality.departmentCode());
    }
}
