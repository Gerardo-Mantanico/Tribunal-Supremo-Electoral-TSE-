package TSE.empadronamiento.platform.client;

import TSE.empadronamiento.platform.shared.security.ServiceCredential;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/**
 * Emite la credencial con la que este servicio se identifica ante otro. Se firma con un secreto distinto al de los
 * usuarios, dura muy poco y solo sirve para el servicio de destino ({@code aud}).
 */
@Component
public class ServiceTokens {
    private final SecretKey key;
    private final String serviceName;
    private final long expirationSeconds;

    public ServiceTokens(@Value("${security.service-jwt.secret}") String secret,
                         @Value("${spring.application.name}") String serviceName,
                         @Value("${security.service-jwt.expiration-seconds:60}") long expirationSeconds) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.serviceName = serviceName;
        this.expirationSeconds = expirationSeconds;
    }

    public String issueFor(String targetService) {
        // Reloj real a propósito: el reloj de prueba solo mueve el calendario electoral, no la seguridad.
        Instant now = Instant.now();
        return Jwts.builder()
                .issuer(serviceName)
                .subject(serviceName)
                .audience().add(targetService).and()
                .claim("role", ServiceCredential.ROLE)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(expirationSeconds)))
                .signWith(key)
                .compact();
    }
}
