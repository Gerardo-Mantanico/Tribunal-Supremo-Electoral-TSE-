package TSE.gateway;

import io.netty.channel.ConnectTimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.webflux.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.net.ConnectException;

/** Traduce los fallos del enrutamiento sin revelar direcciones ni nombres internos. */
@Component
@Order(-2)
public class GatewayErrorHandler implements ErrorWebExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GatewayErrorHandler.class);

    private final ProblemWriter problems;

    public GatewayErrorHandler(ProblemWriter problems) {
        this.problems = problems;
    }

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable error) {
        if (exchange.getResponse().isCommitted()) {
            return Mono.error(error);
        }
        HttpStatus status = statusOf(error);
        if (status.is5xxServerError()) {
            log.atWarn().addKeyValue("traceId", TraceFilter.traceIdOf(exchange))
                    .addKeyValue("status", status.value()).addKeyValue("cause", error.toString())
                    .log("Request could not be routed");
        }
        return problems.write(exchange, status, detailOf(status));
    }

    private static HttpStatus statusOf(Throwable error) {
        return switch (error) {
            case ResponseStatusException known -> {
                HttpStatus status = HttpStatus.resolve(known.getStatusCode().value());
                yield status == null ? HttpStatus.INTERNAL_SERVER_ERROR : status;
            }
            case ConnectTimeoutException timeout -> HttpStatus.GATEWAY_TIMEOUT;
            case ConnectException refused -> HttpStatus.SERVICE_UNAVAILABLE;
            case IOException broken -> HttpStatus.BAD_GATEWAY;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }

    private static String detailOf(HttpStatus status) {
        return switch (status) {
            case NOT_FOUND -> "The requested resource does not exist";
            case BAD_GATEWAY -> "The service closed the connection before answering";
            case SERVICE_UNAVAILABLE -> "The service is not available, try again later";
            case GATEWAY_TIMEOUT -> "The service did not answer in time";
            default -> status.is5xxServerError() ? "Unexpected error" : "The request could not be processed";
        };
    }
}
