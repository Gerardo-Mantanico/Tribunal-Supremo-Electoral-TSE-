package TSE.empadronamiento.platform.client;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/** Parámetros de resiliencia comunes a las llamadas entre servicios ({@code resilience.*}). */
@ConfigurationProperties("resilience")
public record ResilienceSettings(@DefaultValue("3") int maxAttempts,
                                 @DefaultValue("200ms") Duration retryInitialWait,
                                 @DefaultValue("2") double retryMultiplier,
                                 @DefaultValue("50") float failureRateThreshold,
                                 @DefaultValue("10") int slidingWindow,
                                 @DefaultValue("5") int minimumCalls,
                                 @DefaultValue("15s") Duration openDuration,
                                 @DefaultValue("2") int halfOpenCalls) {
}
