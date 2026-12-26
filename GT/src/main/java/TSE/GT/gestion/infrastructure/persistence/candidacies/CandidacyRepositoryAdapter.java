package TSE.GT.gestion.infrastructure.persistence.candidacies;

import TSE.GT.gestion.core.moduleapi.CandidacyQueryApi;
import TSE.GT.gestion.core.moduleapi.CandidacySummary;
import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.gestion.domain.*;
import org.springframework.stereotype.Repository;
import java.util.*;
import java.util.stream.Collectors;

@Repository
public class CandidacyRepositoryAdapter implements CandidacyRepository, CandidacyQueryApi {
    private final CandidacyJpaRepository repository;
    public CandidacyRepositoryAdapter(CandidacyJpaRepository repository) {
        this.repository = repository;
    }
    public Candidacy save(Candidacy c) { return repository.save(CandidacyJpaEntity.fromDomain(c)).toDomain(); }
    public Optional<Candidacy> findById(UUID id) { return repository.findById(id).map(CandidacyJpaEntity::toDomain); }
    public List<Candidacy> findByElection(UUID e, Candidacy.Status s, Position p, String m) { return repository.findByElectionId(e).stream().map(CandidacyJpaEntity::toDomain).filter(c -> s == null || c.status() == s).filter(c -> p == null || c.position() == p).filter(c -> m == null || m.equals(c.municipalityCode())).toList(); }
    public boolean existsActiveForCandidate(UUID e, String cui) { return repository.existsByElectionIdAndCandidateCuiAndStatusNot(e,cui,Candidacy.Status.RECHAZADO); }
    public boolean existsActiveForPartyAndPosition(UUID e, UUID partyId, Position position) {
        return repository.existsByElectionIdAndPartyIdAndPositionAndStatusNot(e, partyId, position, Candidacy.Status.RECHAZADO);
    }
    public boolean existsActiveForPartyAndPositionAndMunicipality(UUID e, UUID partyId, Position position, String municipalityCode) {
        return repository.existsByElectionIdAndPartyIdAndPositionAndMunicipalityCodeAndStatusNot(
                e, partyId, position, municipalityCode, Candidacy.Status.RECHAZADO);
    }
    public boolean isApprovedPhoto(UUID fileId) { return repository.existsApprovedWithPhoto(fileId); }
    public boolean existsApprovedForMunicipality(UUID e, String m) { return findByElection(e,Candidacy.Status.APROBADO,Position.ALCALDIA,m).stream().findAny().isPresent(); }
    public List<CandidacySummary> approvedForElection(UUID e) {
        return findByElection(e,Candidacy.Status.APROBADO,null,null).stream()
                .map(c -> new CandidacySummary(c.id(), c.electionId(), c.partyId(), c.candidateCui(),
                        c.candidateName(), c.position(), c.municipalityCode(), c.photoFileId()))
                .toList();
    }
}
