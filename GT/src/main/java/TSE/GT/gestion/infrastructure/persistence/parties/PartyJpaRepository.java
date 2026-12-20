package TSE.GT.gestion.infrastructure.persistence.parties;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.UUID;

public interface PartyJpaRepository extends JpaRepository<PartyJpaEntity, UUID> {
    List<PartyJpaEntity> findByElectionId(UUID electionId);
    @Query("select count(p)>0 from PartyJpaEntity p where p.electionId=:e and lower(trim(p.name))=lower(trim(:v)) and p.status <> TSE.GT.gestion.domain.Party.PartyStatus.RECHAZADO") boolean existsActiveByName(@Param("e") UUID e, @Param("v") String v);
    @Query("select count(p)>0 from PartyJpaEntity p where p.electionId=:e and lower(trim(p.acronym))=lower(trim(:v)) and p.status <> TSE.GT.gestion.domain.Party.PartyStatus.RECHAZADO") boolean existsActiveByAcronym(@Param("e") UUID e, @Param("v") String v);
    @Query("select count(p)>0 from PartyJpaEntity p where p.electionId=:e and p.representativeCui=:v and p.status <> TSE.GT.gestion.domain.Party.PartyStatus.RECHAZADO") boolean existsActiveByRepresentative(@Param("e") UUID e, @Param("v") String v);
    @Query("select count(p)>0 from PartyJpaEntity p where p.logoFileId=:f and p.status = TSE.GT.gestion.domain.Party.PartyStatus.APROBADO") boolean existsApprovedWithLogo(@Param("f") UUID fileId);
}
