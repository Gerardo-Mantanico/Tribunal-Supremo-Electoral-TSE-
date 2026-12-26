package TSE.votacion.voting.infrastructure.persistence;

import TSE.votacion.voting.domain.Participation;
import TSE.votacion.voting.domain.ParticipationRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public class ParticipationRepositoryAdapter implements ParticipationRepository {
    private final ParticipationJpaRepository repository;

    public ParticipationRepositoryAdapter(ParticipationJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public boolean registerOnce(Participation value) {
        return repository.insertIfAbsent(value.electionId(), value.citizenCui(), value.tableId(),
                value.votedOn()) == 1;
    }

    @Override
    public boolean existsByElectionAndCitizen(UUID electionId, String citizenCui) {
        return repository.existsByElectionIdAndCitizenCui(electionId, citizenCui);
    }

    @Override
    public long countByElection(UUID electionId) {
        return repository.countByElectionId(electionId);
    }
}
