package TSE.votacion.replica.core.moduleapi;

/** Estados que este servicio conoce: la elección llega aquí ya programada. */
public enum ElectionState {
    PROGRAMADA,
    ABIERTA,
    CERRADA,
    PUBLICADA
}
