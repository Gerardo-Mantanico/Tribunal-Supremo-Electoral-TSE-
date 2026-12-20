package TSE.GT.electorado.infrastructure.persistence.registration;

import TSE.GT.electorado.domain.VoterRegistration;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "voter_registration", schema = "registration")
public class VoterRegistrationJpaEntity {
    @Id private UUID id;
    @Column(name = "election_id", nullable = false) private UUID electionId;
    @Column(name = "citizen_cui", nullable = false, length = 13) private String citizenCui;
    @Column(name = "table_id", nullable = false) private UUID tableId;
    @Column(name = "center_id", nullable = false) private UUID centerId;
    @Column(name = "department_code", nullable = false, length = 4) private String departmentCode;
    @Column(name = "municipality_code", nullable = false, length = 6) private String municipalityCode;
    @Column(name = "enabled_at_registration", nullable = false) private boolean enabledAtRegistration;
    @Column(name = "registered_at", nullable = false) private Instant registeredAt;

    protected VoterRegistrationJpaEntity() { }

    private VoterRegistrationJpaEntity(VoterRegistration value) {
        id = value.id(); electionId = value.electionId(); citizenCui = value.citizenCui();
        tableId = value.tableId(); centerId = value.centerId(); departmentCode = value.departmentCode();
        municipalityCode = value.municipalityCode(); enabledAtRegistration = value.enabledAtRegistration();
        registeredAt = value.registeredAt();
    }

    static VoterRegistrationJpaEntity fromDomain(VoterRegistration value) { return new VoterRegistrationJpaEntity(value); }

    VoterRegistration toDomain() {
        return new VoterRegistration(id, electionId, citizenCui, tableId, centerId, departmentCode,
                municipalityCode, enabledAtRegistration, registeredAt);
    }
}
