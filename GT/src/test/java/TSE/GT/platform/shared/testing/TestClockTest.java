package TSE.GT.platform.shared.testing;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class TestClockTest {
    @Test
    void updatesTheInstantSeenThroughZoneViews() {
        TestClock clock = new TestClock(Instant.parse("2027-01-01T00:00:00Z"), ZoneOffset.UTC);
        var guatemalaClock = clock.withZone(java.time.ZoneId.of("America/Guatemala"));

        clock.setInstant(Instant.parse("2027-06-20T12:00:00Z"));

        Instant target = Instant.parse("2027-06-20T12:00:00Z");
        assertThat(Duration.between(target, clock.instant()))
                .isBetween(Duration.ZERO, Duration.ofSeconds(1));
        assertThat(Duration.between(target, guatemalaClock.instant()))
                .isBetween(Duration.ZERO, Duration.ofSeconds(1));
        assertThat(guatemalaClock.getZone()).isEqualTo(java.time.ZoneId.of("America/Guatemala"));
    }

    @Test
    void endpointIsAbsentUnlessExplicitlyEnabled() {
        new ApplicationContextRunner()
                .withUserConfiguration(EndpointConfiguration.class)
                .withPropertyValues("app.testing.clock-enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(TestClockEndpoint.class));
    }

    @Test
    void endpointCanBeEnabledByAnExplicitProductionOverride() {
        new ApplicationContextRunner()
                .withUserConfiguration(EndpointConfiguration.class)
                .withPropertyValues("app.testing.clock-enabled=true")
                .run(context -> assertThat(context).hasSingleBean(TestClockEndpoint.class));
    }

    @Configuration(proxyBeanMethods = false)
    @Import(TestClockEndpoint.class)
    static class EndpointConfiguration {
        @Bean
        TestClock testClock() {
            return new TestClock(Instant.EPOCH, ZoneOffset.UTC);
        }
    }
}
