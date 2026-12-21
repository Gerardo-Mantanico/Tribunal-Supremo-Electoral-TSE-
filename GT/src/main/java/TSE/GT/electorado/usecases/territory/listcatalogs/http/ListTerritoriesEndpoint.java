package TSE.GT.electorado.usecases.territory.listcatalogs.http;

import TSE.GT.electorado.domain.Department;
import TSE.GT.electorado.domain.Municipality;
import TSE.GT.electorado.usecases.territory.listcatalogs.core.ListTerritoriesHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Catálogos territoriales públicos (datos no personales), servidos desde la copia local. */
@RestController
@RequestMapping("/public/territories")
public class ListTerritoriesEndpoint {
    private final ListTerritoriesHandler handler;

    public ListTerritoriesEndpoint(ListTerritoriesHandler handler) {
        this.handler = handler;
    }

    @GetMapping("/departments")
    public List<Department> departments() {
        return handler.departments();
    }

    @GetMapping("/municipalities")
    public List<Municipality> municipalities(@RequestParam(required = false) String departmentCode) {
        return handler.municipalities(departmentCode);
    }
}
