package TSE.GT.gestion.infrastructure.persistence.venues;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TableOccupancyJpaRepository extends JpaRepository<TableOccupancyJpaEntity, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from TableOccupancyJpaEntity s where s.electionId = :electionId and s.municipalityCode = :municipalityCode and s.occupied < s.capacity order by s.centerCode, s.tableCode")
    List<TableOccupancyJpaEntity> findAvailableForUpdate(@Param("electionId") UUID electionId, @Param("municipalityCode") String municipalityCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from TableOccupancyJpaEntity s where s.tableId = :tableId")
    Optional<TableOccupancyJpaEntity> findByIdForUpdate(@Param("tableId") UUID tableId);

    List<TableOccupancyJpaEntity> findByElectionId(UUID electionId);
}
