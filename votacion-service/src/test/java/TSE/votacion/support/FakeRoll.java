package TSE.votacion.support;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/** Empadronamiento de mentira: contesta la consulta interna del padrón o falla a voluntad. */
public final class FakeRoll implements AutoCloseable {
    public enum Mode { FOUND, NOT_FOUND, FORBIDDEN, UNAVAILABLE, SLOW }

    private final HttpServer server;
    private final AtomicInteger calls = new AtomicInteger();
    public volatile Mode mode = Mode.NOT_FOUND;
    public volatile String lastAuthorization;
    public volatile String lastTraceId;

    public FakeRoll() {
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
        server.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        server.createContext("/api/v1/internal/elections/", this::registration);
        server.start();
    }

    public void reset() {
        mode = Mode.NOT_FOUND;
        calls.set(0);
    }

    public int calls() {
        return calls.get();
    }

    public String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    private void registration(HttpExchange exchange) throws IOException {
        calls.incrementAndGet();
        lastAuthorization = exchange.getRequestHeaders().getFirst("Authorization");
        lastTraceId = exchange.getRequestHeaders().getFirst("X-Trace-Id");
        String[] path = exchange.getRequestURI().getPath().split("/");
        switch (mode) {
            case FOUND -> respond(exchange, 200, """
                    {"electionId":"%s","citizenCui":"%s","tableId":"50000000-0000-0000-0000-000000000001",
                     "centerId":"60000000-0000-0000-0000-000000000001","departmentCode":"01",
                     "municipalityCode":"0101","registeredAt":"2027-10-20T12:00:00Z"}"""
                    .formatted(path[5], path[7]));
            case NOT_FOUND -> respond(exchange, 404, "{\"status\":404,\"detail\":\"No registrado\"}");
            case FORBIDDEN -> respond(exchange, 403, "{\"status\":403,\"detail\":\"Prohibido\"}");
            case UNAVAILABLE -> respond(exchange, 503, "{\"status\":503,\"detail\":\"Mantenimiento\"}");
            case SLOW -> {
                try {
                    Thread.sleep(1500);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
                exchange.close();
            }
        }
    }

    private static void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type",
                status >= 400 ? "application/problem+json" : "application/json");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    @Override
    public void close() {
        server.stop(0);
    }
}
