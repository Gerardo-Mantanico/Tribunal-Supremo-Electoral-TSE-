package TSE.votacion.support;

import TSE.votacion.replica.core.moduleapi.ElectionSnapshot;
import TSE.votacion.replica.core.moduleapi.ElectionState;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

public final class Fixtures {
    public static final UUID ELECTION_ID = UUID.fromString("70000000-0000-0000-0000-000000000001");
    public static final UUID PHOTO_ID = UUID.fromString("80000000-0000-0000-0000-000000000003");

    private Fixtures() {
    }

    public static Clock clock(String instant) {
        return Clock.fixed(Instant.parse(instant), ZoneOffset.UTC);
    }

    public static ElectionSnapshot electionSnapshot(ElectionState state) {
        return new ElectionSnapshot(ELECTION_ID, "DEMO-2026", "Elecciones Demo",
                Instant.parse("2026-10-31T23:59:59Z"), Instant.parse("2026-11-15T12:00:00Z"),
                Instant.parse("2026-11-15T22:00:00Z"), state);
    }
}
