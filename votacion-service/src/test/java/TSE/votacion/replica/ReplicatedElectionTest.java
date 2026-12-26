package TSE.votacion.replica;

import TSE.votacion.replica.core.moduleapi.ElectionState;
import TSE.votacion.replica.domain.ElectionCatalog;
import TSE.votacion.replica.domain.ReplicatedElection;
import TSE.votacion.replica.domain.Voter;
import TSE.votacion.results.domain.ElectionResult;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReplicatedElectionTest {
    private static final Instant START = Instant.parse("2026-11-15T12:00:00Z");
    private static final Instant END = Instant.parse("2026-11-15T22:00:00Z");

    @Test
    void followsTheLifecycleAndIgnoresRepeatedSteps() {
        ReplicatedElection election = scheduled();

        assertThat(election.open(START)).isTrue();
        assertThat(election.open(START.plusSeconds(5))).isFalse();
        assertThat(election.openedAt()).isEqualTo(START);
        assertThat(election.close(END)).isTrue();
        assertThat(election.close(END.plusSeconds(5))).isFalse();
        assertThat(election.open(END)).isFalse();
        assertThat(election.closedAt()).isEqualTo(END);
        assertThat(election.publish()).isTrue();
        assertThat(election.publish()).isFalse();
        assertThat(election.close(END)).isFalse();
        assertThat(election.state()).isEqualTo(ElectionState.PUBLICADA);
    }

    @Test
    void rejectsSkippedSteps() {
        ReplicatedElection election = scheduled();

        assertThatThrownBy(() -> election.close(END)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(election::publish).isInstanceOf(IllegalStateException.class);
        election.open(START);
        assertThatThrownBy(election::publish).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsIncompleteReplicatedData() {
        assertThatThrownBy(() -> ReplicatedElection.scheduled(UUID.randomUUID(), "E", "E", START, END, START))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ElectionCatalog(Map.of("0101", "01"), List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Voter(UUID.randomUUID(), "123", UUID.randomUUID(), UUID.randomUUID(), "01",
                "0101", START)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void resultsArePublishedOnceAndInOrder() {
        ElectionResult tallied = ElectionResult.tallied(UUID.randomUUID(), END);
        ElectionResult preliminary = tallied.publishPreliminary(END);
        ElectionResult published = preliminary.publishFinal(END);

        assertThatThrownBy(() -> tallied.publishFinal(END)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> preliminary.publishPreliminary(END)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> published.publishFinal(END)).isInstanceOf(IllegalStateException.class);
    }

    private static ReplicatedElection scheduled() {
        return ReplicatedElection.scheduled(UUID.randomUUID(), "E", "Elección", START, START, END);
    }
}
