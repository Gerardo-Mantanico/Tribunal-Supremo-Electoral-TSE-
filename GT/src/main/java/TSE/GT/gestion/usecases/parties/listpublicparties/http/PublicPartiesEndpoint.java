package TSE.GT.gestion.usecases.parties.listpublicparties.http;

import TSE.GT.gestion.usecases.parties.listpublicparties.core.ListPublicPartiesHandler;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/public/elections/{electionId}/parties")
public class PublicPartiesEndpoint {
    private final ListPublicPartiesHandler handler;

    public PublicPartiesEndpoint(ListPublicPartiesHandler handler) {
        this.handler = handler;
    }

    @GetMapping
    public List<PublicPartyResponse> approved(@PathVariable UUID electionId) {
        return handler.execute(electionId).stream().map(PublicPartyResponse::from).toList();
    }
}
