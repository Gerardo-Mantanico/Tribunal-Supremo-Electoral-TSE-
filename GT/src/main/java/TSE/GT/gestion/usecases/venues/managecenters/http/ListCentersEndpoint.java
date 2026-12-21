package TSE.GT.gestion.usecases.venues.managecenters.http;

import TSE.GT.gestion.usecases.venues.managecenters.core.ListCentersHandler;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/elections/{electionId}/centers")
public class ListCentersEndpoint {
    private final ListCentersHandler handler;

    public ListCentersEndpoint(ListCentersHandler handler) {
        this.handler = handler;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<ListCentersResponse> list(@PathVariable UUID electionId,
                                          @RequestParam(required = false) String department,
                                          @RequestParam(required = false) String municipality) {
        return handler.execute(electionId, department, municipality).stream().map(ListCentersResponse::from).toList();
    }
}
