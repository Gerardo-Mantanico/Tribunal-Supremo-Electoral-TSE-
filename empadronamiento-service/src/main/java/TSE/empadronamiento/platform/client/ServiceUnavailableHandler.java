package TSE.empadronamiento.platform.client;

import TSE.empadronamiento.platform.shared.web.ProblemResponses;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Un servicio caído o lento se informa como 503 o 504 en Problem Details, nunca como error interno. */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ServiceUnavailableHandler {
    @ExceptionHandler(ServiceUnavailableException.class)
    ResponseEntity<ProblemDetail> handle(ServiceUnavailableException exception, HttpServletRequest request,
                                         HttpServletResponse response) {
        HttpStatus status = exception.isTimeout() ? HttpStatus.GATEWAY_TIMEOUT : HttpStatus.SERVICE_UNAVAILABLE;
        return ProblemResponses.error(status, exception.isTimeout() ? "Service timeout" : "Service unavailable",
                exception.getMessage(), request, response);
    }
}
