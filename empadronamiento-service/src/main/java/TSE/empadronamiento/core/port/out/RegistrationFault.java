package TSE.empadronamiento.core.port.out;

import TSE.empadronamiento.domain.Cui;

/** Punto donde el perfil demo provoca el fallo del paso 4 para mostrar la compensación. En producción no existe. */
public interface RegistrationFault {
    void beforeRegistering(Cui citizen);
}
