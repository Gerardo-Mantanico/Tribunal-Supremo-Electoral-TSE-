package TSE.GT.electorado.usecases.territory.listcatalogs.http;

import TSE.GT.electorado.domain.Department;

public record DepartmentResponse(
        String code, String name
) {
    public static DepartmentResponse from(Department department) {
        return new DepartmentResponse(
                department.code(), department.name());
    }
}
