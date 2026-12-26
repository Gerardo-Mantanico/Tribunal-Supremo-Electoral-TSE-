package TSE.GT.api;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Credencial de servicio: solo entra a /internal, solo si va dirigida a este servicio, y nunca a lo demás. */
@Testcontainers
@ActiveProfiles("demo")
@SpringBootTest(properties = {"files.storage.type=local", "demo.renap.mode=stub",
        "security.jwt.secret=" + InternalApiSecurityTest.USER_SECRET,
        "security.service-jwt.secret=" + InternalApiSecurityTest.SERVICE_SECRET})
@AutoConfigureMockMvc
class InternalApiSecurityTest {
    static final String USER_SECRET = "user-secret-for-tests-with-32-bytes-or-more";
    static final String SERVICE_SECRET = "service-secret-for-tests-with-32-bytes-or-more";
    private static final String ME = "monolito-electoral";
    private static final String SCHEDULED_ELECTION = "70000000-0000-0000-0000-000000000002";

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17");

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired MockMvc mvc;

    @Test
    void serviceCredentialReadsCitizensAndReservesSeats() throws Exception {
        String token = token(SERVICE_SECRET, "SERVICE", ME, Duration.ofMinutes(1));
        mvc.perform(get("/internal/citizens/2000000000040").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.municipalityCode").value("0201"))
                .andExpect(jsonPath("$.email").value("citizen40@demo.tse.gt"));

        UUID reservation = UUID.randomUUID();
        for (int attempt = 0; attempt < 2; attempt++) {
            mvc.perform(put("/internal/seat-reservations/{id}", reservation).header("Authorization", token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"electionId\":\"" + SCHEDULED_ELECTION + "\",\"municipalityCode\":\"0101\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.tableCode").value("T21"));
            mvc.perform(delete("/internal/seat-reservations/{id}", UUID.randomUUID()).header("Authorization", token))
                    .andExpect(status().isNoContent());
        }
    }

    @Test
    void renapFailuresKeepTheirMeaning() throws Exception {
        String token = token(SERVICE_SECRET, "SERVICE", ME, Duration.ofMinutes(1));
        mvc.perform(get("/internal/citizens/2000000000098").header("Authorization", token))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        mvc.perform(get("/internal/citizens/1234567890123").header("Authorization", token))
                .andExpect(status().isNotFound());
    }

    @Test
    void internalEndpointsRejectEveryoneElse() throws Exception {
        mvc.perform(get("/internal/citizens/2000000000001")).andExpect(status().isUnauthorized());
        for (String role : new String[]{"ADMIN", "REVIEWER", "CITIZEN"}) {
            mvc.perform(get("/internal/citizens/2000000000001")
                            .header("Authorization", token(USER_SECRET, role, null, Duration.ofMinutes(10))))
                    .andExpect(status().isForbidden());
        }
        String[] invalid = {
                token(USER_SECRET, "SERVICE", ME, Duration.ofMinutes(1)),
                token(SERVICE_SECRET, "SERVICE", "votacion-service", Duration.ofMinutes(1)),
                token(SERVICE_SECRET, "SERVICE", ME, Duration.ofHours(1)),
                token(SERVICE_SECRET, "SERVICE", ME, Duration.ofMinutes(-1)),
                token(SERVICE_SECRET, "ADMIN", ME, Duration.ofMinutes(1))};
        for (String credential : invalid) {
            mvc.perform(get("/internal/citizens/2000000000001").header("Authorization", credential))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Test
    void serviceCredentialCannotUseUserEndpoints() throws Exception {
        mvc.perform(get("/elections/{id}", SCHEDULED_ELECTION)
                        .header("Authorization", token(SERVICE_SECRET, "SERVICE", ME, Duration.ofMinutes(1))))
                .andExpect(status().isForbidden());
    }

    @Test
    void traceIdIsPropagatedAndSanitized() throws Exception {
        mvc.perform(get("/public/territories/departments").header("X-Trace-Id", "traza-demo-0001"))
                .andExpect(header().string("X-Trace-Id", "traza-demo-0001"));
        mvc.perform(get("/public/territories/departments").header("X-Trace-Id", "x\" inyectado"))
                .andExpect(header().string("X-Trace-Id", org.hamcrest.Matchers.matchesPattern("[a-f0-9-]{36}")));
    }

    private static String token(String secret, String role, String audience, Duration lifetime) {
        Instant now = Instant.now();
        var builder = Jwts.builder().subject("empadronamiento-service").claim("role", role)
                .issuedAt(Date.from(now)).expiration(Date.from(now.plus(lifetime)))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8)));
        if (audience != null) {
            builder.audience().add(audience);
        }
        return "Bearer " + builder.compact();
    }
}
