package TSE.GT.electorado.infrastructure.persistence.registration;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.UUID;

public interface TableSlotJpaRepository extends JpaRepository<TableSlotJpaEntity, UUID> {
    @Query("select s from TableSlotJpaEntity s where s.electionId = :electionId and s.municipalityCode = :municipalityCode and s.occupied < s.capacity order by s.centerCode, s.tableCode")
    List<TableSlotJpaEntity> findAvailable(@Param("electionId") UUID electionId, @Param("municipalityCode") String municipalityCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from TableSlotJpaEntity s where s.electionId = :electionId and s.municipalityCode = :municipalityCode and s.occupied < s.capacity order by s.centerCode, s.tableCode")
    List<TableSlotJpaEntity> findAvailableForUpdate(@Param("electionId") UUID electionId, @Param("municipalityCode") String municipalityCode);

    List<TableSlotJpaEntity> findByElectionIdOrderByDepartmentCodeAscMunicipalityCodeAscCenterCodeAscTableCodeAsc(UUID electionId);
}
