package TSE.empadronamiento.platform.shared.trace;

import org.slf4j.MDC;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Identificador de traza de la operación en curso. Vive en el MDC (por eso aparece en cada log JSON) y viaja
 * entre servicios en el encabezado {@value #HEADER}, tanto en HTTP como en los mensajes de RabbitMQ.
 */
public final class TraceContext {
    public static final String HEADER = "X-Trace-Id";
    public static final String MDC_KEY = "traceId";
    /** Solo se aceptan identificadores opacos: un valor libre permitiría inyectar datos en los logs. */
    private static final Pattern VALID = Pattern.compile("[A-Za-z0-9-]{8,64}");

    private TraceContext() {
    }

    public static String currentOrNew() {
        String current = MDC.get(MDC_KEY);
        return current != null ? current : UUID.randomUUID().toString();
    }

    public static String validOrNew(String candidate) {
        return candidate != null && VALID.matcher(candidate).matches() ? candidate : UUID.randomUUID().toString();
    }

    /** Ejecuta la acción con la traza indicada y restaura la anterior al terminar. */
    public static void runWith(String traceId, Runnable action) {
        String previous = MDC.get(MDC_KEY);
        MDC.put(MDC_KEY, validOrNew(traceId));
        try {
            action.run();
        } finally {
            if (previous == null) {
                MDC.remove(MDC_KEY);
            } else {
                MDC.put(MDC_KEY, previous);
            }
        }
    }
}
