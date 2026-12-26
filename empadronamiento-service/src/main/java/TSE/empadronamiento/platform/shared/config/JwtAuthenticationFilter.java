package TSE.empadronamiento.platform.shared.config;

import TSE.empadronamiento.platform.shared.security.ServiceCredential;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Set;

/**
 * Valida el JWT en este servicio, aunque el Gateway ya lo haya hecho. Hay dos tipos de credencial, cada una con
 * su secreto: la de usuario (la emite el monolito) y la de servicio (rol SERVICE). Un token de usuario nunca
 * puede obtener el rol SERVICE ni al revés.
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private static final Set<String> USER_ROLES = Set.of("ADMIN", "REVIEWER", "CITIZEN");

    private final SecretKey userKey;
    private final SecretKey serviceKey;
    private final String serviceName;

    public JwtAuthenticationFilter(@Value("${security.jwt.secret}") String userSecret,
                                   @Value("${security.service-jwt.secret}") String serviceSecret,
                                   @Value("${spring.application.name}") String serviceName) {
        this.userKey = Keys.hmacShaKeyFor(userSecret.getBytes(StandardCharsets.UTF_8));
        this.serviceKey = Keys.hmacShaKeyFor(serviceSecret.getBytes(StandardCharsets.UTF_8));
        this.serviceName = serviceName;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            authenticate(header.substring(7));
        }
        filterChain.doFilter(request, response);
    }

    private void authenticate(String token) {
        Claims claims = parse(token, userKey);
        if (claims == null || !USER_ROLES.contains(role(claims))) {
            claims = parse(token, serviceKey);
            if (claims == null || !isServiceCredentialForMe(claims)) {
                SecurityContextHolder.clearContext();
                return;
            }
        }
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                claims.getSubject(), null, List.of(new SimpleGrantedAuthority("ROLE_" + role(claims)))));
    }

    private boolean isServiceCredentialForMe(Claims claims) {
        return ServiceCredential.ROLE.equals(role(claims))
                && claims.getSubject() != null
                && claims.getAudience() != null && claims.getAudience().contains(serviceName)
                && claims.getIssuedAt() != null && claims.getExpiration() != null
                && Duration.between(claims.getIssuedAt().toInstant(), claims.getExpiration().toInstant())
                        .compareTo(ServiceCredential.MAX_LIFETIME) <= 0;
    }

    private static String role(Claims claims) {
        return String.valueOf(claims.get("role"));
    }

    private static Claims parse(String token, SecretKey key) {
        try {
            return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
        } catch (JwtException | IllegalArgumentException invalid) {
            return null;
        }
    }
}
