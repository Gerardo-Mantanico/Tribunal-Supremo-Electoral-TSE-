package TSE.empadronamiento.platform.shared.web;

import TSE.empadronamiento.platform.shared.trace.TraceContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import java.net.URI;

/** Formato único de error (Problem Details con traceId) para los manejadores de la plataforma y de los módulos. */
public final class ProblemResponses {
    private ProblemResponses() {
    }

    public static ResponseEntity<ProblemDetail> error(HttpStatusCode status, String title, String detail,
                                                      HttpServletRequest request, HttpServletResponse response) {
        return ResponseEntity.status(status).body(problem(status, title, detail, request, response));
    }

    public static ProblemDetail problem(HttpStatusCode status, String title, String detail,
                                        HttpServletRequest request, HttpServletResponse response) {
        String traceId = TraceContext.currentOrNew();
        response.setHeader(TraceContext.HEADER, traceId);

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail == null ? title : detail);
        problem.setType(URI.create("urn:tse:problem:" + status.value()));
        problem.setTitle(title);
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("traceId", traceId);
        return problem;
    }
}
