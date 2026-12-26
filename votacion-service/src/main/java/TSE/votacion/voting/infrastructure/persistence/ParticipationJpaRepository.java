package TSE.votacion.voting.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.UUID;

public interface ParticipationJpaRepository extends JpaRepository<ParticipationJpaEntity, ParticipationJpaEntity.Key> {
    boolean existsByElectionIdAndCitizenCui(UUID electionId, String citizenCui);

    long countByElectionId(UUID electionId);

    @Modifying
    @Query(nativeQuery = true, value = """
            insert into voting.participation (election_id, citizen_cui, table_id, voted_on)
            values (:electionId, :citizenCui, :tableId, :votedOn)
            on conflict (election_id, citizen_cui) do nothing""")
    int insertIfAbsent(UUID electionId, String citizenCui, UUID tableId, LocalDate votedOn);
}
