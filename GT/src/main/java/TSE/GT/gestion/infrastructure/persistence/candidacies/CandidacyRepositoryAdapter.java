package TSE.GT.gestion.infrastructure.persistence.candidacies;

import TSE.GT.gestion.core.moduleapi.CandidacyQueryApi;
import TSE.GT.gestion.core.moduleapi.BallotApi;
import TSE.GT.gestion.core.moduleapi.CandidacySummary;
import TSE.GT.gestion.core.moduleapi.PartyQueryApi;
import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.gestion.domain.*;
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

    @Override
    public List<BallotApi.BallotEntry> ballotFor(UUID electionId, String municipalityCode) {
        return findByElection(electionId, Candidacy.Status.APROBADO, null, null).stream()
                .filter(c -> c.municipalityCode() == null || c.municipalityCode().equals(municipalityCode))
                .map(c -> {
                    var party = parties.requireById(c.partyId());
                    return new BallotApi.BallotEntry(c.id(), c.position(), c.municipalityCode(),
                            c.candidateName(), party.name(), party.acronym(), c.photoFileId());
                })
                .toList();
    }
}
