package TSE.empadronamiento.platform.client;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/** {@code GET /actuator/circuits} (ADMIN): estado de los circuitos, para observar cómo abren y se recuperan. */
@Component
@Endpoint(id = "circuits")
public class CircuitsEndpoint {
    private final CircuitBreakerRegistry circuits;

    public CircuitsEndpoint(CircuitBreakerRegistry circuits) {
        this.circuits = circuits;
    }

    @ReadOperation
    public List<Circuit> circuits() {
        return circuits.getAllCircuitBreakers().stream()
                .map(circuit -> new Circuit(circuit.getName(), circuit.getState().name(),
                        circuit.getMetrics().getFailureRate(), circuit.getMetrics().getNumberOfBufferedCalls(),
                        circuit.getMetrics().getNumberOfNotPermittedCalls()))
                .sorted(Comparator.comparing(Circuit::name)).toList();
    }

    public record Circuit(String name, String state, float failureRate, int bufferedCalls, long notPermittedCalls) {
    }
}
