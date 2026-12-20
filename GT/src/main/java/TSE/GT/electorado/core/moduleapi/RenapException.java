package TSE.GT.electorado.core.moduleapi;

public class RenapException extends RuntimeException {
    private final int statusCode;
    private final String detail;

    public RenapException(int statusCode, String detail) {
        super(detail);
        this.statusCode = statusCode;
        this.detail = detail;
    }

    public int statusCode() {
        return statusCode;
    }

    public String detail() {
        return detail;
    }
}
