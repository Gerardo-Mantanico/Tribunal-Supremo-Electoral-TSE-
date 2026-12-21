package TSE.GT.gestion.usecases.candidacies.listcandidacies.http;

import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.gestion.domain.Candidacy;
import TSE.GT.gestion.usecases.candidacies.listcandidacies.core.ListCandidaciesHandler;
import TSE.GT.gestion.usecases.candidacies.listcandidacies.core.ListCandidaciesQuery;
import TSE.GT.gestion.usecases.parties.getparty.http.StaffOrRepresentative;
import TSE.GT.platform.shared.web.PageResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/candidacies")
public class ListCandidaciesEndpoint {
    private final ListCandidaciesHandler handler;
    public ListCandidaciesEndpoint(ListCandidaciesHandler handler) { this.handler=handler; }

    @GetMapping
    @PreAuthorize("hasAnyRole('REVIEWER','ADMIN','CITIZEN')")
    public PageResponse<ListCandidaciesResponse> list(@RequestParam UUID electionId,
                                        @RequestParam(required=false) Candidacy.Status status,
                                        @RequestParam(required=false) Position position,
                                        @RequestParam(required=false) String municipality,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(handler.execute(new ListCandidaciesQuery(electionId, status, position, municipality,
                StaffOrRepresentative.representativeCui()))
                .stream().map(ListCandidaciesResponse::from).toList(), page, size);
    }
}
