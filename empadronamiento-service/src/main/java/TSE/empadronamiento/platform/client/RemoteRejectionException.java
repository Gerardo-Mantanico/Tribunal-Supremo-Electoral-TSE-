package TSE.empadronamiento.platform.client;

/** Respuesta 4xx de otro servicio: es una decisión, no un fallo; no se reintenta ni afecta al circuito. */
public class RemoteRejectionException extends RuntimeException {
    private final int status;

    public RemoteRejectionException(int status, String detail) {
        super(detail);
        this.status = status;
    }

    public int status() {
        return status;
    }
}
