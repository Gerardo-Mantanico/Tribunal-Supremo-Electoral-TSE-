package TSE.empadronamiento.platform.shared.testing;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

@Configuration(proxyBeanMethods = false)
public class TestClockConfiguration {
    @Bean
    public TestClock testClock() {
        return new TestClock(Instant.now(), ZoneOffset.UTC);
    }

    @Bean
    public Clock clock(TestClock testClock) {
        return testClock;
    }
}
