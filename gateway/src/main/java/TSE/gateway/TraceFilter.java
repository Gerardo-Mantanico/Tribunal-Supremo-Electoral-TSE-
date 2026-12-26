package TSE.gateway;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Primer filtro: fija la traza de la operación, la reenvía al servicio, la devuelve al cliente y deja una línea de
 * log por petición. Un valor de traza con otro formato se reemplaza, porque permitiría inyectar datos en los logs.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TraceFilter implements WebFilter {
    public static final String HEADER = "X-Trace-Id";
    private static final String ATTRIBUTE = TraceFilter.class.getName();
    private static final Pattern VALID = Pattern.compile("[A-Za-z0-9-]{8,64}");
    private static final Logger log = LoggerFactory.getLogger(TraceFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        long start = System.nanoTime();
        List<String> received = exchange.getRequest().getHeaders().getOrDefault(HEADER, List.of());
        String traceId = received.size() == 1 && VALID.matcher(received.getFirst()).matches()
                ? received.getFirst() : UUID.randomUUID().toString();
        exchange.getAttributes().put(ATTRIBUTE, traceId);
        // Al confirmar la respuesta: el servicio también devuelve la traza y el encabezado saldría repetido.
        exchange.getResponse().beforeCommit(() -> {
            exchange.getResponse().getHeaders().set(HEADER, traceId);
            return Mono.empty();
        });
        ServerWebExchange traced = exchange.mutate()
                .request(request -> request.headers(headers -> headers.set(HEADER, traceId))).build();
        return chain.filter(traced).doFinally(signal -> logRequest(traced, traceId, start));
    }

    static String traceIdOf(ServerWebExchange exchange) {
        return exchange.getAttribute(ATTRIBUTE);
    }

    private static void logRequest(ServerWebExchange exchange, String traceId, long start) {
        if (exchange.getRequest().getURI().getRawPath().startsWith("/actuator/")) {
            return;
        }
        Route route = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ROUTE_ATTR);
        log.atInfo().addKeyValue("traceId", traceId)
                .addKeyValue("method", exchange.getRequest().getMethod().name())
                .addKeyValue("path", exchange.getRequest().getURI().getRawPath())
                .addKeyValue("route", route == null ? "none" : route.getId())
                .addKeyValue("status", String.valueOf(exchange.getResponse().getStatusCode()))
                .addKeyValue("durationMs", (System.nanoTime() - start) / 1_000_000)
                .log("Request handled");
    }
}
