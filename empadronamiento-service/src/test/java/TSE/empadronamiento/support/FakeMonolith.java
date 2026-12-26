package TSE.empadronamiento.support;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;

/** Monolito de mentira con las mismas reglas de idempotencia que el real, y fallos a voluntad. */
public final class FakeMonolith implements AutoCloseable {
    public enum Mode { OK, UNAVAILABLE, SLOW, FULL, SLOW_THEN_FULL, FORBIDDEN }

    private final HttpServer server;
    private final Set<String> reserved = ConcurrentHashMap.newKeySet();
    private final List<String> calls = new CopyOnWriteArrayList<>();
    public volatile Mode citizens = Mode.OK;
    public volatile Mode reservations = Mode.OK;
    public volatile Mode releases = Mode.OK;
    public volatile String birthDate = "1990-01-01";
    public volatile String lastTraceId;
    public volatile String lastAuthorization;

    public FakeMonolith() {
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/api/v1/internal/citizens/", this::citizen);
        server.createContext("/api/v1/internal/seat-reservations/", this::seat);
        server.start();
    }

    public void reset() {
        citizens = reservations = releases = Mode.OK;
        birthDate = "1990-01-01";
        reserved.clear();
        calls.clear();
    }

    public String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    public Set<String> reserved() {
        return reserved;
    }

    public long calls(String method) {
        return calls.stream().filter(method::equals).count();
    }

    private void citizen(HttpExchange exchange) throws IOException {
        calls.add("CITIZEN");
        lastTraceId = exchange.getRequestHeaders().getFirst("X-Trace-Id");
        lastAuthorization = exchange.getRequestHeaders().getFirst("Authorization");
        if (!fails(exchange, citizens)) {
            respond(exchange, 200, """
                    {"cui":"x","birthDate":"%s","enabled":true,"departmentCode":"01","municipalityCode":"0101",
                     "email":"persona@demo.gt"}""".formatted(birthDate));
        }
    }

    private void seat(HttpExchange exchange) throws IOException {
        String id = exchange.getRequestURI().getPath().substring("/api/v1/internal/seat-reservations/".length());
        calls.add(exchange.getRequestMethod());
        if (exchange.getRequestMethod().equals("DELETE")) {
            if (!fails(exchange, releases)) {
                reserved.remove(id);
                respond(exchange, 204, "");
            }
            return;
        }
        if (reservations == Mode.FULL) {
            respond(exchange, 409, "{\"status\":409,\"detail\":\"No seat is available\"}");
            return;
        }
        if (reservations == Mode.SLOW_THEN_FULL) {
            reservations = Mode.FULL;
            reserved.add(id);
            fails(exchange, Mode.SLOW);
            return;
        }
        // En modo lento el lugar SÍ se toma, pero la respuesta no llega a tiempo: el caso incierto.
        if (reservations != Mode.UNAVAILABLE) {
            reserved.add(id);
        }
        if (!fails(exchange, reservations)) {
            respond(exchange, 200, """
                    {"tableId":"50000000-0000-0000-0000-000000000021","tableCode":"T21",
                     "centerId":"60000000-0000-0000-0000-000000000021","centerCode":"C21",
                     "departmentCode":"01","municipalityCode":"0101"}""");
        }
    }

    private static boolean fails(HttpExchange exchange, Mode mode) throws IOException {
        if (mode == Mode.UNAVAILABLE) {
            respond(exchange, 503, "{\"status\":503,\"detail\":\"RENAP no disponible\"}");
            return true;
        }
        if (mode == Mode.FORBIDDEN) {
            respond(exchange, 403, "{\"status\":403,\"detail\":\"Forbidden\"}");
            return true;
        }
        if (mode == Mode.SLOW) {
            try {
                Thread.sleep(2500);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            exchange.close();
            return true;
        }
        return false;
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        exchange.getRequestBody().readAllBytes();
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type",
                status >= 400 ? "application/problem+json" : "application/json");
        exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
