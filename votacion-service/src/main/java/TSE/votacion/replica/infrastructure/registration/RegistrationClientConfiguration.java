package TSE.votacion.replica.infrastructure.registration;

import TSE.votacion.platform.client.ResilienceSettings;
import TSE.votacion.platform.client.ResilientCaller;
import TSE.votacion.platform.client.ServiceClientFactory;
import TSE.votacion.replica.core.port.out.RegistrationSource;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration(proxyBeanMethods = false)
class RegistrationClientConfiguration {
    private static final String SERVICE = "empadronamiento-service";

    @Bean
    RegistrationSource registrationSource(ServiceClientFactory clients, ResilienceSettings settings,
                                          CircuitBreakerRegistry circuits,
                                          @Value("${clients.roll.read-timeout:2s}") Duration timeout) {
        return new HttpRegistrationSource(SERVICE, clients.clientFor(SERVICE, timeout),
                new ResilientCaller("empadronamiento-padron", SERVICE, settings, circuits, null));
    }
}
