package TSE.empadronamiento.platform.shared.config;

import TSE.empadronamiento.platform.shared.security.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import static TSE.empadronamiento.platform.shared.web.ProblemResponses.error;
import static TSE.empadronamiento.platform.shared.web.ProblemResponses.problem;

import java.util.List;
import java.util.Map;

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

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ProblemDetail> handleDataConflict(
            DataIntegrityViolationException exception, HttpServletRequest request, HttpServletResponse response) {
        return error(HttpStatus.CONFLICT, "Conflict",
                "El registro ya existe o viola una restricción de datos", request, response);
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
        if (CurrentUser.loginOrNull() == null) {
            return error(HttpStatus.UNAUTHORIZED, "Authentication required",
                    "A valid Bearer token is required to access this resource", request, response);
        }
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

    /** UUID, número o enum mal formado en la ruta o en los parámetros. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ProblemDetail> handleTypeMismatch(
            MethodArgumentTypeMismatchException exception, HttpServletRequest request, HttpServletResponse response) {
        return error(HttpStatus.BAD_REQUEST, "Bad request",
                "El valor del parámetro '" + exception.getName() + "' no es válido", request, response);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<ProblemDetail> handleUploadTooLarge(
            MaxUploadSizeExceededException exception, HttpServletRequest request, HttpServletResponse response) {
        return error(HttpStatus.CONTENT_TOO_LARGE, "File too large",
                "El archivo supera el tamaño máximo permitido", request, response);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemDetail> handleUnexpected(
            Exception exception, HttpServletRequest request, HttpServletResponse response) {
        // Errores del propio Spring MVC (ruta inexistente, método no permitido, parámetro faltante...):
        // ya traen su código 4xx y no son fallos internos.
        if (exception instanceof ErrorResponse known && known.getStatusCode().is4xxClientError()) {
            return ResponseEntity.status(known.getStatusCode()).headers(known.getHeaders())
                    .body(problem(known.getStatusCode(), known.getBody().getTitle(), known.getBody().getDetail(),
                            request, response));
        }
        ResponseEntity<ProblemDetail> body = error(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error",
                "Ocurrió un error inesperado", request, response);
        log.error("Unexpected error on {} {} (traceId={})", request.getMethod(), request.getRequestURI(),
                response.getHeader("X-Trace-Id"), exception);
        return body;
    }
}
