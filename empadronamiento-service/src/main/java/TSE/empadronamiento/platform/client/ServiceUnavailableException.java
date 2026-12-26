package TSE.empadronamiento.platform.client;

/** Otro servicio no pudo atender: agotó los reintentos, venció el tiempo o su circuito está abierto. */
public class ServiceUnavailableException extends RuntimeException {
    private final String service;
    private final boolean timeout;
    private final boolean retryable;

    public ServiceUnavailableException(String service, String detail, boolean timeout, boolean retryable,
                                       Throwable cause) {
        super(detail, cause);
        this.service = service;
        this.timeout = timeout;
        this.retryable = retryable;
    }

    public String service() {
        return service;
    }

    public boolean isTimeout() {
        return timeout;
    }

    boolean isRetryable() {
        return retryable;
    }
}
