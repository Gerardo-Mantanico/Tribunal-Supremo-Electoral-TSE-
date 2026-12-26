package TSE.empadronamiento.platform.client;

import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadFullException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.net.http.HttpTimeoutException;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Ejecuta una llamada a otro servicio como Reintento( Circuito( Mamparo( llamada ))).
 * Solo se reintenta lo transitorio (502, 503, 504, tiempo agotado, conexión rechazada) y con espera exponencial; un
 * 4xx nunca se reintenta. Cada intento cuenta para el circuito y, con el circuito abierto, no se llama.
 */
public final class ResilientCaller {
    private static final Logger log = LoggerFactory.getLogger(ResilientCaller.class);
    private static final Set<Integer> TRANSIENT = Set.of(502, 503, 504);

    private final String service;
    private final CircuitBreaker circuit;
    private final Retry retry;
    private final Bulkhead bulkhead;

    /** @param bulkhead límite de llamadas simultáneas, o {@code null} si la llamada no lo necesita */
    public ResilientCaller(String name, String service, ResilienceSettings settings, CircuitBreakerRegistry circuits,
                           Bulkhead bulkhead) {
        this.service = service;
        this.bulkhead = bulkhead;
        this.circuit = circuits.circuitBreaker(name, CircuitBreakerConfig.custom()
                .failureRateThreshold(settings.failureRateThreshold())
                .slidingWindowSize(settings.slidingWindow())
                .minimumNumberOfCalls(settings.minimumCalls())
                .waitDurationInOpenState(settings.openDuration())
                .permittedNumberOfCallsInHalfOpenState(settings.halfOpenCalls())
                .automaticTransitionFromOpenToHalfOpenEnabled(true)
                .recordException(failure -> failure instanceof ServiceUnavailableException)
                .ignoreExceptions(RemoteRejectionException.class, BulkheadFullException.class)
                .build());
        this.circuit.getEventPublisher().onStateTransition(event ->
                log.warn("Circuit {} changed: {}", name, event.getStateTransition()));
        this.retry = Retry.of(name, RetryConfig.custom()
                .maxAttempts(settings.maxAttempts())
                .intervalFunction(IntervalFunction.ofExponentialBackoff(settings.retryInitialWait(),
                        settings.retryMultiplier()))
                .retryOnException(failure -> failure instanceof ServiceUnavailableException unavailable
                        && unavailable.isRetryable())
                .build());
        this.retry.getEventPublisher().onRetry(event -> log.warn("Retrying {} attempt={} cause={}", name,
                event.getNumberOfRetryAttempts(), event.getLastThrowable().getMessage()));
    }

    public <T> T call(Supplier<T> request) {
        Supplier<T> attempt = () -> translate(request);
        if (bulkhead != null) {
            attempt = Bulkhead.decorateSupplier(bulkhead, attempt);
        }
        try {
            return Retry.decorateSupplier(retry, CircuitBreaker.decorateSupplier(circuit, attempt)).get();
        } catch (CallNotPermittedException open) {
            throw new ServiceUnavailableException(service, "El circuito hacia " + service
                    + " está abierto; inténtelo de nuevo en unos segundos", false, false, open);
        } catch (BulkheadFullException full) {
            throw new ServiceUnavailableException(service, "Demasiadas llamadas simultáneas a " + service,
                    false, false, full);
        }
    }

    private <T> T translate(Supplier<T> request) {
        try {
            return request.get();
        } catch (RestClientResponseException response) {
            HttpStatusCode status = response.getStatusCode();
            if (status.is4xxClientError()) {
                throw new RemoteRejectionException(status.value(), detail(response));
            }
            throw new ServiceUnavailableException(service, service + " respondió " + status.value() + ": "
                    + detail(response), status.value() == 504, TRANSIENT.contains(status.value()), response);
        } catch (ResourceAccessException unreachable) {
            boolean timeout = unreachable.getCause() instanceof HttpTimeoutException;
            throw new ServiceUnavailableException(service, timeout ? service + " no respondió a tiempo"
                    : "No se pudo conectar con " + service, timeout, true, unreachable);
        } catch (RestClientException unreadable) {
            throw new ServiceUnavailableException(service, service + " devolvió una respuesta no válida",
                    false, false, unreadable);
        } catch (IllegalStateException noInstances) {
            // El balanceador no encontró instancias registradas en Eureka.
            throw new ServiceUnavailableException(service, "No hay instancias disponibles de " + service,
                    false, true, noInstances);
        }
    }

    /** Conserva el detalle del Problem Details remoto, que explica el rechazo en términos del negocio. */
    private static String detail(RestClientResponseException response) {
        try {
            ProblemBody problem = response.getResponseBodyAs(ProblemBody.class);
            return problem == null || problem.detail() == null ? response.getStatusText() : problem.detail();
        } catch (RuntimeException notAProblem) {
            return response.getStatusText();
        }
    }

    record ProblemBody(String detail) {
    }
}
