package TSE.GT.renap.api;

import org.springframework.http.HttpStatusCode;

public class RenapException extends RuntimeException {
    private final HttpStatusCode status;
    private final String detail;

    public RenapException(HttpStatusCode status, String detail) {
        super(detail);
        this.status = status;
        this.detail = detail;
    }

    public HttpStatusCode status() {
        return status;
    }

    public String detail() {
        return detail;
    }
}
