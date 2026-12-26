package TSE.votacion.voting.infrastructure.persistence;

import TSE.votacion.voting.domain.Participation;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "participation", schema = "voting")
@IdClass(ParticipationJpaEntity.Key.class)
public class ParticipationJpaEntity {
    @Id @Column(name = "election_id") private UUID electionId;
    @Id @Column(name = "citizen_cui", length = 13) private String citizenCui;
    @Column(name = "table_id", nullable = false) private UUID tableId;
    @Column(name = "voted_on", nullable = false) private LocalDate votedOn;
    protected ParticipationJpaEntity() { }
    private ParticipationJpaEntity(Participation value) { electionId=value.electionId(); citizenCui=value.citizenCui(); tableId=value.tableId(); votedOn=value.votedOn(); }
    static ParticipationJpaEntity fromDomain(Participation value) { return new ParticipationJpaEntity(value); }
    public static class Key implements Serializable {
        public UUID electionId;
        public String citizenCui;
        public Key() { }
        @Override public boolean equals(Object other) {
            return other instanceof Key key && java.util.Objects.equals(electionId, key.electionId)
                    && java.util.Objects.equals(citizenCui, key.citizenCui);
        }
        @Override public int hashCode() { return java.util.Objects.hash(electionId, citizenCui); }
    }
    Participation toDomain() { return new Participation(electionId, citizenCui, tableId, votedOn); }
}
