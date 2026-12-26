package TSE.empadronamiento.platform.shared.testing;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

public final class TestClock extends Clock {
    private final AtomicReference<State> state;
    private final ZoneId zone;

    public TestClock(Instant initialInstant, ZoneId zone) {
        this(new AtomicReference<>(new State(Objects.requireNonNull(initialInstant), System.nanoTime())), zone);
    }

    private TestClock(AtomicReference<State> state, ZoneId zone) {
        this.state = state;
        this.zone = Objects.requireNonNull(zone);
    }

    public void setInstant(Instant instant) {
        state.set(new State(Objects.requireNonNull(instant), System.nanoTime()));
    }

    @Override
    public ZoneId getZone() {
        return zone;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return new TestClock(state, zone);
    }

    @Override
    public Instant instant() {
        State current = state.get();
        return current.instant().plusNanos(System.nanoTime() - current.nanoTime());
    }

    private record State(Instant instant, long nanoTime) {
    }
}
