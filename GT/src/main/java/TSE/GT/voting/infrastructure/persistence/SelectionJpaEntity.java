package TSE.GT.voting.infrastructure.persistence;

import TSE.GT.voting.domain.Selection;
import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "selection", schema = "voting")
@IdClass(SelectionJpaEntity.Key.class)
public class SelectionJpaEntity {
    @Id @Column(name = "ballot_id") private UUID ballotId;
    @Id @Enumerated(EnumType.STRING) @Column(name = "position", length = 10) private TSE.GT.gestion.core.moduleapi.Position position;
    @Column(name = "candidacy_id") private UUID candidacyId;
    @Column(nullable = false) private boolean blank;
    protected SelectionJpaEntity() { }
    private SelectionJpaEntity(UUID ballotId, Selection value) { this.ballotId=ballotId; position=value.position(); candidacyId=value.candidacyId(); blank=value.blank(); }
    static SelectionJpaEntity fromDomain(UUID ballotId, Selection value) { return new SelectionJpaEntity(ballotId, value); }
    public UUID ballotId() { return ballotId; }
    public TSE.GT.gestion.core.moduleapi.Position position() { return position; }
    public UUID candidacyId() { return candidacyId; }
    public boolean blank() { return blank; }
    public Selection toDomain() { return new Selection(position, candidacyId, blank); }
    public static class Key implements java.io.Serializable {
        public UUID ballotId;
        public TSE.GT.gestion.core.moduleapi.Position position;
        public Key() { }
        @Override public boolean equals(Object other) {
            return other instanceof Key key && java.util.Objects.equals(ballotId, key.ballotId)
                    && position == key.position;
        }
        @Override public int hashCode() { return java.util.Objects.hash(ballotId, position); }
    }
}
