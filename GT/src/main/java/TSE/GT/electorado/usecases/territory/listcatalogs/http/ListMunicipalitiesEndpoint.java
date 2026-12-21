package TSE.GT.electorado.usecases.territory.listcatalogs.http;

import TSE.GT.electorado.usecases.territory.listcatalogs.core.ListTerritoriesHandler;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/public/territories/municipalities")
public class ListMunicipalitiesEndpoint {
    private final ListTerritoriesHandler handler;

    public ListMunicipalitiesEndpoint(ListTerritoriesHandler handler) {
        this.handler = handler;
    }

    /** Catálogo público (datos no personales), servido desde la copia local. */
    @GetMapping
    public List<MunicipalityResponse> municipalities(@RequestParam(required = false) String departmentCode) {
        return handler.municipalities(departmentCode).stream().map(MunicipalityResponse::from).toList();
    }
}
