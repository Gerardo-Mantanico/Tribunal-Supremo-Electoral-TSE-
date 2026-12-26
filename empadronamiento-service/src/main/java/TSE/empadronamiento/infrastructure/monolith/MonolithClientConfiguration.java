package TSE.empadronamiento.infrastructure.monolith;

import TSE.empadronamiento.platform.client.ResilienceSettings;
import TSE.empadronamiento.platform.client.ResilientCaller;
import TSE.empadronamiento.platform.client.ServiceClientFactory;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Dos circuitos hacia el monolito. Consultar un ciudadano depende de RENAP y puede ser lento: lleva su propio
 * circuito y un mamparo, para que un RENAP caído no impida reservar ni, sobre todo, liberar lugares.
 */
@Configuration(proxyBeanMethods = false)
class MonolithClientConfiguration {
    static final String MONOLITH = "monolito-electoral";

    @Bean
    MonolithCitizenDirectory citizenDirectory(ServiceClientFactory clients, ResilienceSettings settings,
                                              CircuitBreakerRegistry circuits,
                                              @Value("${clients.citizens.read-timeout:4s}") Duration timeout,
                                              @Value("${clients.citizens.max-concurrent:10}") int maxConcurrent) {
        Bulkhead bulkhead = Bulkhead.of("monolito-renap", BulkheadConfig.custom()
                .maxConcurrentCalls(maxConcurrent).maxWaitDuration(Duration.ZERO).build());
        return new MonolithCitizenDirectory(clients.clientFor(MONOLITH, timeout),
                new ResilientCaller("monolito-renap", MONOLITH, settings, circuits, bulkhead));
    }

    @Bean
    MonolithSeatReservations seatReservations(ServiceClientFactory clients, ResilienceSettings settings,
                                              CircuitBreakerRegistry circuits,
                                              @Value("${clients.seats.read-timeout:2s}") Duration timeout) {
        return new MonolithSeatReservations(clients.clientFor(MONOLITH, timeout),
                new ResilientCaller("monolito-mesas", MONOLITH, settings, circuits, null));
    }
}
