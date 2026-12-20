package TSE.GT.gestion.core.moduleapi;

import java.util.UUID;

public final class ElectionEvents {
    private ElectionEvents() {
    }

    public record ElectionScheduled(UUID electionId) {
    }

    public record ElectionOpened(UUID electionId) {
    }

    public record ElectionClosed(UUID electionId) {
    }

    public record ElectionPublished(UUID electionId) {
    }
}
