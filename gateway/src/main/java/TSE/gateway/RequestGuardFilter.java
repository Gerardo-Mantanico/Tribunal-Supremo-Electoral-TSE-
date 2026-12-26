package TSE.gateway;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Rechaza rutas que un servicio podría interpretar distinto que el Gateway, oculta las internas y descarta los
 * encabezados que solo tendrían sentido si los escribiera la propia plataforma.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class RequestGuardFilter implements WebFilter {
    private static final Set<String> HIDDEN_SEGMENTS = Set.of("internal", "actuator");
    private static final Set<String> UNTRUSTED_HEADERS = Set.of("forwarded", "x-real-ip", "x-original-url",
            "x-rewrite-url", "x-http-method-override", "x-http-method", "x-method-override");
    private static final List<String> UNTRUSTED_PREFIXES =
            List.of("x-forwarded-", "x-internal-", "x-service-", "x-user-");

    private final ProblemWriter problems;

    public RequestGuardFilter(ProblemWriter problems) {
        this.problems = problems;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getURI().getRawPath();
        // Ninguna ruta del sistema necesita caracteres codificados.
        if (path.contains("%") || path.contains(";") || path.contains("\\") || path.contains("//")
                || path.contains("/.")) {
            return problems.write(exchange, HttpStatus.BAD_REQUEST, "The request path is not valid");
        }
        boolean ownHealth = path.equals("/actuator/health") || path.startsWith("/actuator/health/");
        if (!ownHealth && Arrays.stream(path.toLowerCase(Locale.ROOT).split("/"))
                .anyMatch(HIDDEN_SEGMENTS::contains)) {
            return problems.write(exchange, HttpStatus.NOT_FOUND, "The requested resource does not exist");
        }
        return chain.filter(exchange.mutate()
                .request(request -> request.headers(RequestGuardFilter::removeUntrusted)).build());
    }

    private static void removeUntrusted(HttpHeaders headers) {
        List.copyOf(headers.headerNames()).stream().filter(RequestGuardFilter::isUntrusted).forEach(headers::remove);
    }

    private static boolean isUntrusted(String header) {
        String name = header.toLowerCase(Locale.ROOT);
        return UNTRUSTED_HEADERS.contains(name) || UNTRUSTED_PREFIXES.stream().anyMatch(name::startsWith);
    }
}
