package TSE.GT.support;

import TSE.GT.gestion.domain.Candidacy;
import TSE.GT.gestion.core.moduleapi.Position;
import TSE.GT.gestion.domain.Election;
import TSE.GT.gestion.core.moduleapi.ElectionState;
import TSE.GT.platform.files.domain.FileVisibility;
import TSE.GT.platform.files.domain.StoredFile;
import TSE.GT.gestion.domain.Party;
import TSE.GT.gestion.core.moduleapi.CandidacySummary;
import TSE.GT.gestion.core.moduleapi.ElectionSnapshot;
import TSE.GT.gestion.core.moduleapi.PartySummary;
import TSE.GT.gestion.core.moduleapi.PartyStatus;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

public final class Fixtures {
    public static final UUID ELECTION_ID = UUID.fromString("70000000-0000-0000-0000-000000000001");
    public static final UUID PARTY_ID = UUID.fromString("10000000-0000-0000-0000-000000000001");
    public static final UUID PARTY_2_ID = UUID.fromString("10000000-0000-0000-0000-000000000002");
    public static final UUID LOGO_ID = UUID.fromString("80000000-0000-0000-0000-000000000001");
    public static final UUID DOC_ID = UUID.fromString("80000000-0000-0000-0000-000000000002");
    public static final UUID PHOTO_ID = UUID.fromString("80000000-0000-0000-0000-000000000003");
    public static final UUID LEGAL_ID = UUID.fromString("80000000-0000-0000-0000-000000000004");
    public static final String REP_CUI = "2000000000001";

    private Fixtures() {
    }

    public static Clock clock(String instant) {
        return Clock.fixed(Instant.parse(instant), ZoneOffset.UTC);
    }

    public static Election election(ElectionState state) {
        return new Election(ELECTION_ID, "DEMO-2026", "Elecciones Demo",
                Instant.parse("2026-10-01T23:59:59Z"),
                Instant.parse("2026-10-15T23:59:59Z"),
                Instant.parse("2026-10-31T23:59:59Z"),
                Instant.parse("2026-11-15T12:00:00Z"),
                Instant.parse("2026-11-15T22:00:00Z"),
                state, 0);
    }

    public static ElectionSnapshot electionSnapshot(ElectionState state) {
        Election election = election(state);
        return new ElectionSnapshot(election.id(), election.code(), election.name(), election.partyDeadline(),
                election.candidacyDeadline(), election.registrationDeadline(), election.votingStart(),
                election.votingEnd(), election.state(), election.version());
    }

    public static CandidacySummary candidacySummary(Candidacy candidacy) {
        return new CandidacySummary(candidacy.id(), candidacy.electionId(), candidacy.partyId(),
                candidacy.candidateCui(), candidacy.candidateName(), candidacy.position(),
                candidacy.municipalityCode(), candidacy.photoFileId());
    }

    public static Party party(UUID id, Party.PartyStatus status, String representativeCui) {
        return new Party(id, ELECTION_ID, "Partido Alianza Demo", "PAD", "11111111",
                LOGO_ID, DOC_ID, representativeCui, status, 0, Instant.parse("2026-10-02T12:00:00Z"));
    }

    public static PartySummary partySummary(Party party) {
        return new PartySummary(party.id(), party.electionId(), party.name(), party.acronym(),
                party.representativeCui(), PartyStatus.valueOf(party.status().name()));
    }

    public static Candidacy presidential(UUID id, String partyId, String name, String candidateCui) {
        return new Candidacy(id, ELECTION_ID, UUID.fromString(partyId), candidateCui, name,
                Position.PRESIDENCIA, null, Candidacy.Status.APROBADO, PHOTO_ID, LEGAL_ID, 0,
                Instant.parse("2026-10-08T12:00:00Z"));
    }

    public static Candidacy mayoral(UUID id, UUID partyId, String municipality, String name, String candidateCui) {
        return new Candidacy(id, ELECTION_ID, partyId, candidateCui, name,
                Position.ALCALDIA, municipality, Candidacy.Status.APROBADO, PHOTO_ID, LEGAL_ID, 0,
                Instant.parse("2026-10-08T12:00:00Z"));
    }

    public static StoredFile file(UUID id, String kind, String uploadedBy) {
        return new StoredFile(id, "demo", "key-" + id, "file.png", "image/png", 1024,
                FileVisibility.PRIVATE, kind, null, uploadedBy, Instant.parse("2026-10-01T12:00:00Z"));
    }
}
