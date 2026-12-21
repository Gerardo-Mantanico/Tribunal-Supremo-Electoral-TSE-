package TSE.GT.electorado.usecases.territory.listcatalogs.http;

import TSE.GT.electorado.usecases.territory.listcatalogs.core.ListTerritoriesHandler;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/public/territories/departments")
public class ListDepartmentsEndpoint {
    private final ListTerritoriesHandler handler;

    public ListDepartmentsEndpoint(ListTerritoriesHandler handler) {
        this.handler = handler;
    }

    /** Catálogo público (datos no personales), servido desde la copia local. */
    @GetMapping
    public List<DepartmentResponse> departments() {
        return handler.departments().stream().map(DepartmentResponse::from).toList();
    }
}
