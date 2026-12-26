package TSE.gateway;

import com.sun.net.httpserver.HttpServer;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;

/** Gateway real frente a servicios simulados que anotan lo que reciben. Notificaciones no tiene instancias. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "eureka.client.enabled=false", "security.jwt.secret=" + GatewayRoutingTest.SECRET,
        "spring.cloud.gateway.server.webflux.httpclient.response-timeout=500ms"})
class GatewayRoutingTest {
    static final String SECRET = "user-secret-for-tests-with-32-bytes-or-more";
    static final String OTHER_SECRET = "service-secret-for-tests-with-32-bytes-or-more";
    private static final String ID = "10000000-0000-0000-0000-000000000001";
    private static final List<Received> RECEIVED = new CopyOnWriteArrayList<>();
    private static final HttpServer MONOLITH = backend("monolito");
    private static final HttpServer REGISTRATION = backend("empadronamiento");
    private static final HttpServer VOTING = backend("votacion");

    record Received(String service, String path, Map<String, List<String>> headers) {
    }

    @LocalServerPort int port;
    private final HttpClient client = HttpClient.newHttpClient();

    @DynamicPropertySource
    static void instances(DynamicPropertyRegistry registry) {
        Map.of("monolito-electoral", MONOLITH, "empadronamiento-service", REGISTRATION, "votacion-service", VOTING)
                .forEach((name, server) -> registry.add(
                        "spring.cloud.discovery.client.simple.instances." + name + "[0].uri",
                        () -> "http://127.0.0.1:" + server.getAddress().getPort()));
    }

    @BeforeEach
    void clear() {
        RECEIVED.clear();
    }

    @AfterAll
    static void stop() {
        List.of(MONOLITH, REGISTRATION, VOTING).forEach(server -> server.stop(0));
    }

    @ParameterizedTest
    @CsvSource({
            "/elections/ID/ballot, votacion", "/elections/ID/vote, votacion",
            "/elections/ID/results/final/publish, votacion", "/elections/ID/results/preliminary/publish, votacion",
            "/test/clock/votacion, votacion",
            "/elections/ID/registration, empadronamiento", "/elections/ID/registration/me, empadronamiento",
            "/registration-sagas, empadronamiento", "/registration-sagas/ID, empadronamiento",
            "/test/clock/empadronamiento, empadronamiento",
            "/elections/ID, monolito", "/elections/ID/centers, monolito", "/parties/ID/reviews, monolito",
            "/candidacies, monolito", "/centers/ID/tables, monolito", "/territories/sync, monolito",
            "/test/clock, monolito"})
    void sendsEachPathToItsService(String path, String service) throws Exception {
        String full = "/api/v1" + path.replace("ID", ID) + "?page=1";
        assertThat(get(full, "Authorization", token(SECRET, "ADMIN")).statusCode()).isEqualTo(200);
        assertThat(RECEIVED).singleElement().satisfies(request -> {
            assertThat(request.service()).isEqualTo(service);
            assertThat(request.path()).isEqualTo(full);
        });
    }

    @ParameterizedTest
    @CsvSource({"/public/elections/ID/results/final, votacion", "/public/elections/ID/results/preliminary, votacion",
            "/public/elections/ID/participation, votacion", "/public/elections/current, monolito",
            "/public/elections/ID/parties, monolito", "/public/territories/departments, monolito",
            "/files/ID, monolito"})
    void publicPathsNeedNoToken(String path, String service) throws Exception {
        assertThat(get("/api/v1" + path.replace("ID", ID)).statusCode()).isEqualTo(200);
        assertThat(RECEIVED).singleElement().extracting(Received::service).isEqualTo(service);
    }

    @Test
    void loginAndAccountRegistrationArePublicOnlyWithPost() throws Exception {
        for (String path : List.of("/api/v1/auth/login", "/api/v1/auth/register")) {
            assertThat(send("POST", path).statusCode()).isEqualTo(200);
            assertProblem(get(path), 401);
        }
        assertProblem(send("POST", "/api/v1/files"), 401);
        assertProblem(send("POST", "/api/v1/public/elections/current"), 401);
    }

    @Test
    void rejectsMissingForgedExpiredAndServiceTokens() throws Exception {
        String path = "/api/v1/elections/" + ID;
        assertProblem(get(path), 401);
        for (String credential : List.of("Bearer x", "Basic YTpi", token(OTHER_SECRET, "ADMIN"),
                token(SECRET, "SERVICE"), token(OTHER_SECRET, "SERVICE"), token(SECRET, "OTRO"),
                token(SECRET, "ADMIN", -10))) {
            assertProblem(get(path, "Authorization", credential), 401);
        }
        assertThat(RECEIVED).isEmpty();
    }

    @Test
    void publicPathForwardsOnlyValidTokens() throws Exception {
        String valid = token(SECRET, "CITIZEN");
        get("/api/v1/files/" + ID, "Authorization", valid);
        get("/api/v1/files/" + ID, "Authorization", token(OTHER_SECRET, "SERVICE"));
        assertThat(RECEIVED).hasSize(2);
        assertThat(RECEIVED.get(0).headers().get("Authorization")).containsExactly(valid);
        assertThat(RECEIVED.get(1).headers()).doesNotContainKey("Authorization");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/internal/citizens/1", "/internal/citizens/1", "/api/v1/actuator/health",
            "/actuator/env", "/api/v1/unknown", "/api/v1/elections/1/unknown", "/elections/1", "/"})
    void hidesInternalAndUnknownPaths(String path) throws Exception {
        assertProblem(get(path, "Authorization", token(SECRET, "ADMIN")), 404);
        assertThat(RECEIVED).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/public/../internal/citizens/1", "/api/v1//internal/citizens/1",
            "/api/v1/public/%2e%2e/internal/citizens/1", "/api/v1/files/..%2finternal", "/api/v1/files/1;a=b",
            "/api/v1/%69nternal/citizens/1", "//api/v1/elections/1", "/api/v1/public/./elections/current"})
    void rejectsAmbiguousPaths(String path) throws Exception {
        // Por socket: un cliente HTTP normal podría corregir la ruta antes de enviarla.
        try (Socket socket = new Socket("127.0.0.1", port)) {
            socket.getOutputStream().write(("GET " + path + " HTTP/1.1\r\nHost: localhost\r\nAuthorization: "
                    + token(SECRET, "ADMIN") + "\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
            assertThat(new BufferedReader(new InputStreamReader(socket.getInputStream())).readLine())
                    .contains(" 400 ");
        }
        assertThat(RECEIVED).isEmpty();
    }

    @Test
    void serviceWithoutInstancesIsUnavailable() throws Exception {
        assertProblem(get("/api/v1/notifications", "Authorization", token(SECRET, "ADMIN")), 503);
    }

    @Test
    void slowServiceTimesOut() throws Exception {
        assertProblem(get("/api/v1/elections/" + ID + "/occupancy?slow", "Authorization", token(SECRET, "ADMIN")),
                504);
    }

    @Test
    void traceIsKeptWhenValidAndReplacedOtherwise() throws Exception {
        HttpResponse<String> kept = get("/api/v1/public/elections/current", "X-Trace-Id", "traza-cliente-1");
        assertThat(kept.headers().allValues("X-Trace-Id")).containsExactly("traza-cliente-1");
        assertThat(RECEIVED.getFirst().headers().get("X-trace-id")).containsExactly("traza-cliente-1");

        HttpResponse<String> replaced = get("/api/v1/public/elections/current", "X-Trace-Id", "no valida");
        String created = replaced.headers().firstValue("X-Trace-Id").orElseThrow();
        assertThat(created).matches("[a-f0-9-]{36}");
        assertThat(RECEIVED.getLast().headers().get("X-trace-id")).containsExactly(created);
    }

    @Test
    void dropsHeadersOnlyThePlatformMayWrite() throws Exception {
        get("/api/v1/public/elections/current", "X-Forwarded-For", "10.0.0.1", "X-User-Role", "ADMIN",
                "X-Internal-Token", "a", "X-Original-URL", "/internal", "X-Client", "b");
        assertThat(RECEIVED.getFirst().headers()).containsKey("X-client")
                .doesNotContainKeys("X-forwarded-for", "X-user-role", "X-internal-token", "X-original-url");
    }

    @Test
    void ownHealthIsPublic() throws Exception {
        assertThat(get("/actuator/health").statusCode()).isEqualTo(200);
    }

    private void assertProblem(HttpResponse<String> response, int status) {
        assertThat(response.statusCode()).isEqualTo(status);
        assertThat(response.headers().firstValue("Content-Type")).hasValue("application/problem+json");
        assertThat(response.body()).contains("\"status\":" + status, "\"type\":\"urn:tse:problem:" + status + "\"",
                "\"traceId\":\"" + response.headers().firstValue("X-Trace-Id").orElseThrow() + "\"");
    }

    private HttpResponse<String> get(String path, String... headers) throws Exception {
        return send("GET", path, headers);
    }

    private HttpResponse<String> send(String method, String path, String... headers) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .method(method, HttpRequest.BodyPublishers.noBody());
        if (headers.length > 0) {
            request.headers(headers);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String token(String secret, String role) {
        return token(secret, role, 60);
    }

    private static String token(String secret, String role, long seconds) {
        return "Bearer " + Jwts.builder().subject("prueba").claim("role", role)
                .expiration(Date.from(Instant.now().plusSeconds(seconds)))
                .signWith(Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8))).compact();
    }

    private static HttpServer backend(String name) {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.setExecutor(Executors.newCachedThreadPool(task -> Thread.ofPlatform().daemon().unstarted(task)));
            server.createContext("/", exchange -> {
                RECEIVED.add(new Received(name, exchange.getRequestURI().toString(),
                        Map.copyOf(exchange.getRequestHeaders())));
                if ("slow".equals(exchange.getRequestURI().getQuery())) {
                    try {
                        Thread.sleep(1500);
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    }
                }
                // Los servicios reales también devuelven la traza.
                exchange.getResponseHeaders().set("X-Trace-Id", "traza-del-servicio");
                exchange.sendResponseHeaders(200, 2);
                exchange.getResponseBody().write("ok".getBytes(StandardCharsets.US_ASCII));
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
