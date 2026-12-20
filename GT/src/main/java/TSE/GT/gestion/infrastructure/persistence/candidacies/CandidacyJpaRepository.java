package TSE.GT.gestion.infrastructure.persistence.candidacies;

import TSE.GT.gestion.domain.Candidacy;
import TSE.GT.gestion.core.moduleapi.Position;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;

public interface CandidacyJpaRepository extends JpaRepository<CandidacyJpaEntity, UUID> {
    List<CandidacyJpaEntity> findByElectionId(UUID electionId);
    boolean existsByElectionIdAndCandidateCuiAndStatusNot(UUID electionId, String cui, Candidacy.Status status);
    boolean existsByElectionIdAndPartyIdAndPositionAndStatusNot(UUID electionId, UUID partyId, Position position, Candidacy.Status status);
    boolean existsByElectionIdAndPartyIdAndPositionAndMunicipalityCodeAndStatusNot(
            UUID electionId, UUID partyId, Position position, String municipalityCode, Candidacy.Status status);
    @Query("select count(c)>0 from CandidacyJpaEntity c where c.photoFileId=:f and c.status = TSE.GT.gestion.domain.Candidacy.Status.APROBADO")
    boolean existsApprovedWithPhoto(@Param("f") UUID fileId);
}
