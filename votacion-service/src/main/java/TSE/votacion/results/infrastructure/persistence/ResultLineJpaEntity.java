package TSE.votacion.results.infrastructure.persistence;

import TSE.votacion.replica.core.moduleapi.Position;
import TSE.votacion.results.domain.ResultLine;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name="result_line", schema="results")
public class ResultLineJpaEntity {
    @Id private UUID id;
    @Column(name="election_id", nullable=false) private UUID electionId;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=10) private Position position;
    @Column(nullable=false, length=12) private String scope;
    @Column(name="scope_code", length=6) private String scopeCode;
    @Column(name="candidacy_id") private UUID candidacyId;
    @Column(name="candidate_label") private String candidateLabel;
    @Column(name="party_label") private String partyLabel;
    @Column(nullable=false) private int votes;
    @Column(name="total_ballots", nullable=false) private int totalBallots;
    @Column(nullable=false, precision=5, scale=2) private BigDecimal percentage;
    protected ResultLineJpaEntity() { }
    private ResultLineJpaEntity(ResultLine r) { id=r.id(); electionId=r.electionId(); position=r.position(); scope=r.scope(); scopeCode=r.scopeCode(); candidacyId=r.candidacyId(); candidateLabel=r.candidateLabel(); partyLabel=r.partyLabel(); votes=r.votes(); totalBallots=r.totalBallots(); percentage=r.percentage(); }
    static ResultLineJpaEntity fromDomain(ResultLine r) { return new ResultLineJpaEntity(r); }
    ResultLine toDomain() { return new ResultLine(id,electionId,position,scope,scopeCode,candidacyId,candidateLabel,partyLabel,votes,totalBallots,percentage); }
}
