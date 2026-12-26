package TSE.GT.electorado.infrastructure.web;

import TSE.GT.electorado.core.moduleapi.RenapException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpTimeoutException;

import static TSE.GT.platform.shared.web.ProblemResponses.error;

/** Errores propios de electorado (RENAP). Va antes del manejador general, que captura cualquier excepción. */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ElectoradoExceptionHandler {
    @ExceptionHandler(ResourceAccessException.class)
    ResponseEntity<ProblemDetail> handleUnreachable(
            ResourceAccessException exception, HttpServletRequest request, HttpServletResponse response) {
        if (exception.getCause() instanceof HttpTimeoutException) {
            return error(HttpStatus.GATEWAY_TIMEOUT, "RENAP timeout",
                    "RENAP no respondió dentro del tiempo permitido", request, response);
        }
        return error(HttpStatus.SERVICE_UNAVAILABLE, "RENAP unavailable",
                "No se pudo establecer conexión con RENAP", request, response);
    }

    @ExceptionHandler(RestClientException.class)
    ResponseEntity<ProblemDetail> handleExternalService(
            RestClientException exception, HttpServletRequest request, HttpServletResponse response) {
        return error(HttpStatus.BAD_GATEWAY, "External service failure",
                "No se pudo validar el CUI con RENAP", request, response);
    }

    @ExceptionHandler(RenapException.class)
    ResponseEntity<ProblemDetail> handleRenap(
            RenapException exception, HttpServletRequest request, HttpServletResponse response) {
        HttpStatus status = switch (exception.statusCode()) {
            case 404 -> HttpStatus.NOT_FOUND;
            case 503, 504 -> HttpStatus.SERVICE_UNAVAILABLE;
            default -> HttpStatus.BAD_GATEWAY;
        };
        String title = switch (status.value()) {
            case 404 -> "Citizen not found in RENAP";
            case 503 -> "RENAP unavailable";
            default -> "RENAP integration failure";
        };
        return error(status, title, exception.detail(), request, response);
    }
}
