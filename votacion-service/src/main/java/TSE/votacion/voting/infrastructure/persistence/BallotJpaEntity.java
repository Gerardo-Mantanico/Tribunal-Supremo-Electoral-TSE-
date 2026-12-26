package TSE.votacion.voting.infrastructure.persistence;

import TSE.votacion.voting.domain.Ballot;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "ballot", schema = "voting")
public class BallotJpaEntity {
    @Id private UUID id;
    @Column(name = "election_id", nullable = false) private UUID electionId;
    @Column(name = "municipality_code", nullable = false, length = 6) private String municipalityCode;
    protected BallotJpaEntity() { }
    private BallotJpaEntity(Ballot value) { id=value.id(); electionId=value.electionId(); municipalityCode=value.municipalityCode(); }
    static BallotJpaEntity fromDomain(Ballot value) { return new BallotJpaEntity(value); }
    public UUID id() { return id; }
    public UUID electionId() { return electionId; }
    public String municipalityCode() { return municipalityCode; }
}
