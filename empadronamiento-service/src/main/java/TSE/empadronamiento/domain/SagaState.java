package TSE.empadronamiento.domain;

/**
 * Estado de la SAGA de empadronamiento. INICIADA, COMPLETADA, COMPENSADA y FALLIDA son los que pide el negocio; los
 * intermedios permiten saber, tras una caída, si puede haber un lugar reservado que devolver.
 */
public enum SagaState {
    INICIADA,
    RESERVANDO,
    LUGAR_RESERVADO,
    COMPLETADA,
    COMPENSANDO,
    COMPENSADA,
    FALLIDA;

    public boolean isFinal() {
        return this == COMPLETADA || this == COMPENSADA || this == FALLIDA;
    }
}
