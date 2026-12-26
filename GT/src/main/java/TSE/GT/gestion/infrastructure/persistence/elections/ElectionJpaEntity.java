package TSE.GT.gestion.infrastructure.persistence.elections;

import TSE.GT.gestion.domain.Election;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "election", schema = "elections")
public class ElectionJpaEntity {
    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "party_deadline", nullable = false)
    private Instant partyDeadline;

    @Column(name = "candidacy_deadline", nullable = false)
    private Instant candidacyDeadline;

    @Column(name = "registration_deadline", nullable = false)
    private Instant registrationDeadline;

    @Column(name = "voting_start", nullable = false)
    private Instant votingStart;

    @Column(name = "voting_end", nullable = false)
    private Instant votingEnd;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 14)
    private ElectionState state;

    @Version
    @Column(nullable = false)
    private long version;

    protected ElectionJpaEntity() {
    }

    private ElectionJpaEntity(Election election) {
        id = election.id();
        code = election.code();
        name = election.name();
        partyDeadline = election.partyDeadline();
        candidacyDeadline = election.candidacyDeadline();
        registrationDeadline = election.registrationDeadline();
        votingStart = election.votingStart();
        votingEnd = election.votingEnd();
        state = election.state();
        version = election.version();
    }

    static ElectionJpaEntity fromDomain(Election election) {
        return new ElectionJpaEntity(election);
    }

    Election toDomain() {
        return new Election(id, code, name, partyDeadline, candidacyDeadline,
                registrationDeadline, votingStart, votingEnd, state, version);
    }
}
