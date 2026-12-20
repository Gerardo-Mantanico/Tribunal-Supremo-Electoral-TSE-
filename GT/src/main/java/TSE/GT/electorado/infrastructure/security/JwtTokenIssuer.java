package TSE.GT.electorado.infrastructure.security;

import TSE.GT.electorado.domain.Account;
import TSE.GT.electorado.core.port.out.TokenIssuer;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

@Component
public class JwtTokenIssuer implements TokenIssuer {
    private final SecretKey key;
    private final long expirationSeconds;

    public JwtTokenIssuer(
            @Value("${security.jwt.secret}") String secret,
            @Value("${security.jwt.expiration-seconds:3600}") long expirationSeconds
    ) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationSeconds = expirationSeconds;
    }

    @Override
    public String issue(Account account) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(account.login())
                .claim("cui", account.cui())
                .claim("role", account.role().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(expirationSeconds)))
                .signWith(key)
                .compact();
    }
}
