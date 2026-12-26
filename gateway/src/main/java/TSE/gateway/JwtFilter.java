package TSE.gateway;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Exige un token de usuario válido en todo lo que no sea público. Cada servicio lo vuelve a validar y decide los
 * permisos. En una ruta pública el token válido se reenvía (un archivo privado lo necesita) y uno que no sirve se
 * descarta: la petición sigue como anónima.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class JwtFilter implements WebFilter {
    private static final Set<String> USER_ROLES = Set.of("ADMIN", "REVIEWER", "CITIZEN");
    private static final Set<String> PUBLIC_POST = Set.of("/api/v1/auth/login", "/api/v1/auth/register");
    private static final Pattern PUBLIC_GET = Pattern.compile("/api/v1/(public/.+|files/[^/]+)|/actuator/health(/.*)?");

    private final JwtParser parser;
    private final ProblemWriter problems;

    public JwtFilter(@Value("${security.jwt.secret}") String secret, ProblemWriter problems) {
        this.parser = Jwts.parser().verifyWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).build();
        this.problems = problems;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        if (hasUserToken(request.getHeaders())) {
            return chain.filter(exchange);
        }
        if (!isPublic(request)) {
            return problems.write(exchange, HttpStatus.UNAUTHORIZED, "A valid user token is required");
        }
        return chain.filter(exchange.mutate()
                .request(anonymous -> anonymous.headers(headers -> headers.remove(HttpHeaders.AUTHORIZATION)))
                .build());
    }

    private static boolean isPublic(ServerHttpRequest request) {
        String path = request.getURI().getRawPath();
        return HttpMethod.POST.equals(request.getMethod()) && PUBLIC_POST.contains(path)
                || HttpMethod.GET.equals(request.getMethod()) && PUBLIC_GET.matcher(path).matches();
    }

    private boolean hasUserToken(HttpHeaders headers) {
        List<String> values = headers.getOrDefault(HttpHeaders.AUTHORIZATION, List.of());
        if (values.size() != 1 || !values.getFirst().startsWith("Bearer ")) {
            return false;
        }
        try {
            Claims claims = parser.parseSignedClaims(values.getFirst().substring(7)).getPayload();
            return claims.getSubject() != null && claims.getExpiration() != null
                    && USER_ROLES.contains(String.valueOf(claims.get("role")));
        } catch (JwtException | IllegalArgumentException invalid) {
            return false;
        }
    }
}
