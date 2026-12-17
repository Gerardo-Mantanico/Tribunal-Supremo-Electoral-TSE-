package TSE.GT.candidacies.features.listcandidacies;

import TSE.GT.candidacies.domain.*;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequestMapping("/candidacies")
public class ListCandidaciesEndpoint {
    private final CandidacyRepository repository;
    public ListCandidaciesEndpoint(CandidacyRepository repository) { this.repository=repository; }
    @GetMapping public List<Candidacy> list(@RequestParam UUID electionId,@RequestParam(required=false) Candidacy.Status status,@RequestParam(required=false) Position position,@RequestParam(required=false) String municipality) { return repository.findByElection(electionId,status,position,municipality); }
}
