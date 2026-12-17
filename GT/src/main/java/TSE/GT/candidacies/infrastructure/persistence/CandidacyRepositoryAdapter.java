package TSE.GT.candidacies.infrastructure.persistence;

import TSE.GT.candidacies.api.CandidacyQueryApi;
import TSE.GT.candidacies.api.BallotApi;
import TSE.GT.parties.api.PartyQueryApi;
import TSE.GT.candidacies.domain.*;
import org.springframework.stereotype.Repository;
import java.util.*;
import java.util.stream.Collectors;

@Repository
public class CandidacyRepositoryAdapter implements CandidacyRepository, CandidacyQueryApi, BallotApi {
    private final CandidacyJpaRepository repository;
    private final PartyQueryApi parties;
    public CandidacyRepositoryAdapter(CandidacyJpaRepository repository, PartyQueryApi parties) {
        this.repository = repository;
        this.parties = parties;
    }
    public Candidacy save(Candidacy c) { return repository.save(CandidacyJpaEntity.fromDomain(c)).toDomain(); }
    public Optional<Candidacy> findById(UUID id) { return repository.findById(id).map(CandidacyJpaEntity::toDomain); }
    public List<Candidacy> findByElection(UUID e, Candidacy.Status s, Position p, String m) { return repository.findByElectionId(e).stream().map(CandidacyJpaEntity::toDomain).filter(c -> s == null || c.status() == s).filter(c -> p == null || c.position() == p).filter(c -> m == null || m.equals(c.municipalityCode())).toList(); }
    public boolean existsActiveForCandidate(UUID e, String cui) { return repository.existsByElectionIdAndCandidateCuiAndStatusNot(e,cui,Candidacy.Status.RECHAZADO); }
    public boolean existsApprovedForMunicipality(UUID e, String m) { return findByElection(e,Candidacy.Status.APROBADO,Position.ALCALDIA,m).stream().findAny().isPresent(); }
    public List<Candidacy> approvedForElection(UUID e) { return findByElection(e,Candidacy.Status.APROBADO,null,null); }

    @Override
    public List<BallotApi.BallotEntry> ballotFor(UUID electionId, String municipalityCode) {
        return approvedForElection(electionId).stream()
                .filter(c -> c.municipalityCode() == null || c.municipalityCode().equals(municipalityCode))
                .map(c -> {
                    var party = parties.requireById(c.partyId());
                    return new BallotApi.BallotEntry(c.id(), c.position(), c.municipalityCode(),
                            c.candidateName(), party.name(), party.acronym(), c.photoFileId());
                })
                .toList();
    }
}
