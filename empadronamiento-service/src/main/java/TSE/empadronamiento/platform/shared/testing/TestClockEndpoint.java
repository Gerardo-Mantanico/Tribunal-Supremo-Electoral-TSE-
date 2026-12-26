package TSE.empadronamiento.platform.shared.testing;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("${app.testing.clock-path:/test/clock}")
@PreAuthorize("hasRole('ADMIN')")
@ConditionalOnProperty(name = "app.testing.clock-enabled", havingValue = "true")
public class TestClockEndpoint {
    private static final Logger LOG = LoggerFactory.getLogger(TestClockEndpoint.class);
    private final TestClock clock;

    public TestClockEndpoint(TestClock clock) {
        this.clock = clock;
    }

    @GetMapping
    public ClockResponse currentTime() {
        return new ClockResponse(clock.instant());
    }

    @PutMapping
    public ClockResponse setTime(@Valid @RequestBody SetClockRequest request) {
        Instant previousInstant = clock.instant();
        clock.setInstant(request.instant());
        String actor = SecurityContextHolder.getContext().getAuthentication().getName();
        LOG.warn("Test clock changed by admin '{}': {} -> {}", actor, previousInstant, request.instant());
        return currentTime();
    }

    public record SetClockRequest(@NotNull Instant instant) {
    }

    public record ClockResponse(Instant instant) {
    }
}
