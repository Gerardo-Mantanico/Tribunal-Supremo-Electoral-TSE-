package TSE.empadronamiento.domain;

/** Motivo por el que una SAGA no terminó en empadronamiento. */
public record SagaFailure(Code code, String reason) {
    private static final int MAX_LENGTH = 500;

    public enum Code { NO_ELEGIBLE, SIN_CUPO, CONFLICTO, SERVICIO_NO_DISPONIBLE, TIEMPO_AGOTADO, REGISTRO_FALLIDO,
        INTERRUMPIDA }

    public SagaFailure {
        if (code == null || reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("A saga failure requires a code and a reason");
        }
        reason = reason.length() > MAX_LENGTH ? reason.substring(0, MAX_LENGTH) : reason;
    }
}
