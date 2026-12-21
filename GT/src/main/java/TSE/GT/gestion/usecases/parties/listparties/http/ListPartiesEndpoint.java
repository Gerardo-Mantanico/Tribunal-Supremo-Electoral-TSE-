package TSE.GT.gestion.usecases.parties.listparties.http;

import TSE.GT.gestion.domain.Party;
import TSE.GT.gestion.usecases.parties.getparty.http.StaffOrRepresentative;
import TSE.GT.gestion.usecases.parties.listparties.core.ListPartiesHandler;
import TSE.GT.platform.shared.web.PageResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/parties")
public class ListPartiesEndpoint {
    private final ListPartiesHandler handler;

    public ListPartiesEndpoint(ListPartiesHandler handler) {
        this.handler = handler;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('REVIEWER','ADMIN','CITIZEN')")
    public PageResponse<ListPartiesResponse> list(@RequestParam UUID electionId,
                                    @RequestParam(required = false) Party.PartyStatus status,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "20") int size) {
        return PageResponse.of(handler.execute(electionId, status, StaffOrRepresentative.representativeCui())
                .stream().map(ListPartiesResponse::from).toList(), page, size);
    }
}
