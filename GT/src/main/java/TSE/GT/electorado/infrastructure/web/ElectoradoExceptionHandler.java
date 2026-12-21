package TSE.GT.electorado.infrastructure.web;

import TSE.GT.electorado.core.exception.RegistrationCapacityExceededException;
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
import org.springframework.web.client.RestClientException;

import static TSE.GT.platform.shared.web.ProblemResponses.error;

/** Errores propios de electorado (RENAP y cupos). Va antes del manejador general, que captura cualquier excepción. */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ElectoradoExceptionHandler {
    @ExceptionHandler(RegistrationCapacityExceededException.class)
    ResponseEntity<ProblemDetail> handleRegistrationCapacity(
            RegistrationCapacityExceededException exception,
            HttpServletRequest request, HttpServletResponse response) {
        return error(HttpStatus.CONFLICT, "Conflict", exception.getMessage(), request, response);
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
