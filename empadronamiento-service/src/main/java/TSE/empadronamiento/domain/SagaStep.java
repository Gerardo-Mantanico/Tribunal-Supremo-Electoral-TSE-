package TSE.empadronamiento.domain;

import java.time.Instant;

/** Anotación del historial de la SAGA. */
public record SagaStep(Name name, Outcome outcome, String detail, Instant at) {
    public enum Name { VALIDAR_SOLICITUD, VALIDAR_CIUDADANO, RESERVAR_LUGAR, REGISTRAR_PADRON, CONFIRMAR, LIBERAR_LUGAR }

    public enum Outcome { COMPLETADO, FALLIDO, PENDIENTE }
}
