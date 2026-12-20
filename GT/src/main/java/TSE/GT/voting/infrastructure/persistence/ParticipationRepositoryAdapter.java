package TSE.GT.voting.infrastructure.persistence;
import TSE.GT.voting.domain.*;
import org.springframework.stereotype.Repository;
import java.util.UUID;
@Repository
public class ParticipationRepositoryAdapter implements ParticipationRepository {
    private final ParticipationJpaRepository repository;
    public ParticipationRepositoryAdapter(ParticipationJpaRepository repository) { this.repository=repository; }
    public Participation save(Participation value) { return repository.save(ParticipationJpaEntity.fromDomain(value)).toDomain(); }
    public boolean existsByElectionAndCitizen(UUID electionId, String citizenCui) { return repository.existsByElectionIdAndCitizenCui(electionId, citizenCui); }
    public long countByElection(UUID electionId) { return repository.countByElectionId(electionId); }
}
