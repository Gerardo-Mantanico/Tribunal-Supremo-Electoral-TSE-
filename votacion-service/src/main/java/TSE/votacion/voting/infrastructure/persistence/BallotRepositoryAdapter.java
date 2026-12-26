package TSE.votacion.voting.infrastructure.persistence;

import TSE.votacion.voting.domain.*;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class BallotRepositoryAdapter implements BallotRepository {
    private final BallotJpaRepository ballots;
    private final SelectionJpaRepository selections;

    public BallotRepositoryAdapter(BallotJpaRepository ballots, SelectionJpaRepository selections) {
        this.ballots = ballots;
        this.selections = selections;
    }

    @Override
    public Ballot save(Ballot value) {
        ballots.save(BallotJpaEntity.fromDomain(value));
        value.selections().forEach(selection -> selections.save(SelectionJpaEntity.fromDomain(value.id(), selection)));
        return value;
    }

    @Override
    public long countByElection(UUID electionId) {
        return ballots.countByElectionId(electionId);
    }

    @Override
    public Map<String, Long> countByMunicipality(UUID electionId) {
        return ballots.countByMunicipality(electionId).stream()
                .collect(Collectors.toMap(row -> (String) row[0], row -> ((Number) row[1]).longValue()));
    }

    @Override
    public List<Ballot> findByElection(UUID electionId) {
        List<BallotJpaEntity> entities = ballots.findByElectionId(electionId);
        if (entities.isEmpty()) return List.of();
        List<UUID> ids = entities.stream().map(BallotJpaEntity::id).toList();
        Map<UUID, List<Selection>> byBallot = selections.findByBallotIdIn(ids).stream()
                .collect(Collectors.groupingBy(SelectionJpaEntity::ballotId,
                        Collectors.mapping(SelectionJpaEntity::toDomain, Collectors.toList())));
        return entities.stream()
                .filter(entity -> !byBallot.getOrDefault(entity.id(), List.of()).isEmpty())
                .map(entity -> new Ballot(entity.id(), entity.electionId(), entity.municipalityCode(),
                        byBallot.get(entity.id())))
                .toList();
    }
}
