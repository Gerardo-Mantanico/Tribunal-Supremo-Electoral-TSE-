package TSE.empadronamiento.platform.shared.security;

import java.time.Duration;

/** Reglas de la credencial con la que un servicio se identifica ante otro. */
public final class ServiceCredential {
    public static final String ROLE = "SERVICE";
    /** Vida máxima que un receptor acepta, aunque el emisor pidiera más. */
    public static final Duration MAX_LIFETIME = Duration.ofMinutes(5);

    private ServiceCredential() {
    }
}
