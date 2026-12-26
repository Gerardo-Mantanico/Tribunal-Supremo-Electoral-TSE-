package TSE.notificaciones.domain;

import java.time.Duration;

/** Cuántas veces se intenta un aviso y cuánto se espera entre intentos; la espera crece con cada fallo. */
public record RetryPolicy(int maxAttempts, Duration initialBackoff, double multiplier) {
    private static final Duration MAX_BACKOFF = Duration.ofHours(1);

    public RetryPolicy {
        if (maxAttempts < 1 || initialBackoff == null || initialBackoff.isNegative() || multiplier < 1) {
            throw new IllegalArgumentException("Retry policy is not valid");
        }
    }

    /** Espera después del intento número {@code attempt} (el primero es 1). */
    public Duration backoffAfter(int attempt) {
        double millis = initialBackoff.toMillis() * Math.pow(multiplier, attempt - 1);
        return millis >= MAX_BACKOFF.toMillis() ? MAX_BACKOFF : Duration.ofMillis((long) millis);
    }
}
