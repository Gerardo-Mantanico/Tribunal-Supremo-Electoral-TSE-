package TSE.GT.platform.shared.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolationException;
import TSE.GT.electorado.core.moduleapi.RenapException;
import TSE.GT.electorado.core.exception.RegistrationCapacityExceededException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.RestClientException;
import org.springframework.http.converter.HttpMessageNotReadableException;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ProblemDetail> handleBadRequest(
            IllegalArgumentException exception, HttpServletRequest request, HttpServletResponse response) {
        return error(HttpStatus.BAD_REQUEST, "Bad request", exception.getMessage(), request, response);
    }

    @ExceptionHandler(IllegalStateException.class)
    ResponseEntity<ProblemDetail> handleConflict(
            IllegalStateException exception, HttpServletRequest request, HttpServletResponse response) {
        return error(HttpStatus.CONFLICT, "Conflict", exception.getMessage(), request, response);
    }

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

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ProblemDetail> handleDataConflict(
            DataIntegrityViolationException exception, HttpServletRequest request, HttpServletResponse response) {
        return error(HttpStatus.CONFLICT, "Conflict",
                "La cuenta ya existe o viola una restricción de datos", request, response);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ProblemDetail> handleValidation(
            MethodArgumentNotValidException exception, HttpServletRequest request, HttpServletResponse response) {
        List<Map<String, String>> errors = exception.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> Map.of(
                        "field", fieldError.getField(),
                        "message", fieldError.getDefaultMessage() == null
                                ? "Invalid value" : fieldError.getDefaultMessage()))
                .toList();
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "Validation failed",
                "Uno o más campos no son válidos", request, response);
        problem.setProperty("errors", errors);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(problem);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ProblemDetail> handleConstraintViolation(
            ConstraintViolationException exception, HttpServletRequest request, HttpServletResponse response) {
        return error(HttpStatus.BAD_REQUEST, "Validation failed", exception.getMessage(), request, response);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ProblemDetail> handleMalformedJson(
            HttpMessageNotReadableException exception, HttpServletRequest request, HttpServletResponse response) {
        return error(HttpStatus.BAD_REQUEST, "Malformed JSON",
                "El cuerpo de la solicitud no contiene JSON válido", request, response);
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    ResponseEntity<ProblemDetail> handleAccessDenied(
            org.springframework.security.access.AccessDeniedException exception,
            HttpServletRequest request, HttpServletResponse response) {
        return error(HttpStatus.FORBIDDEN, "Access denied",
                exception.getMessage() == null ? "Access is denied" : exception.getMessage(), request, response);
    }

    @ExceptionHandler(org.springframework.security.core.AuthenticationException.class)
    ResponseEntity<ProblemDetail> handleUnauthenticated(
            org.springframework.security.core.AuthenticationException exception,
            HttpServletRequest request, HttpServletResponse response) {
        return error(HttpStatus.UNAUTHORIZED, "Authentication required",
                exception.getMessage() == null ? "Authentication is required" : exception.getMessage(), request, response);
    }

    @ExceptionHandler(java.util.NoSuchElementException.class)
    ResponseEntity<ProblemDetail> handleNotFound(
            java.util.NoSuchElementException exception, HttpServletRequest request, HttpServletResponse response) {
        return error(HttpStatus.NOT_FOUND, "Not found",
                exception.getMessage() == null ? "Resource not found" : exception.getMessage(), request, response);
    }

    /**
     * Los adaptadores anotados con @Repository pasan por la traduccion de excepciones de Spring,
     * que envuelve las excepciones de negocio en InvalidDataAccessApiUsageException. Se
     * desenvuelve la causa para responder el mismo codigo que si se lanzara directamente.
     */
    @ExceptionHandler(org.springframework.dao.InvalidDataAccessApiUsageException.class)
    ResponseEntity<ProblemDetail> handleTranslatedBusinessError(
            org.springframework.dao.InvalidDataAccessApiUsageException exception,
            HttpServletRequest request, HttpServletResponse response) {
        Throwable cause = exception.getCause();
        if (cause instanceof java.util.NoSuchElementException notFound) {
            return handleNotFound(notFound, request, response);
        }
        if (cause instanceof IllegalStateException conflict) {
            return handleConflict(conflict, request, response);
        }
        if (cause instanceof IllegalArgumentException badRequest) {
            return handleBadRequest(badRequest, request, response);
        }
        return handleUnexpected(exception, request, response);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemDetail> handleUnexpected(
            Exception exception, HttpServletRequest request, HttpServletResponse response) {
        ResponseEntity<ProblemDetail> body = error(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error",
                "Ocurrió un error inesperado", request, response);
        log.error("Unexpected error on {} {} (traceId={})", request.getMethod(), request.getRequestURI(),
                response.getHeader("X-Trace-Id"), exception);
        return body;
    }

    private ResponseEntity<ProblemDetail> error(
            HttpStatus status, String title, String detail,
            HttpServletRequest request, HttpServletResponse response) {
        return ResponseEntity.status(status).body(problem(status, title, detail, request, response));
    }

    private ProblemDetail problem(
            HttpStatus status, String title, String detail,
            HttpServletRequest request, HttpServletResponse response) {
        String traceId = UUID.randomUUID().toString();
        response.setHeader("X-Trace-Id", traceId);

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail == null ? title : detail);
        problem.setType(URI.create("urn:tse:problem:" + status.value()));
        problem.setTitle(title);
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("traceId", traceId);
        return problem;
    }
}
