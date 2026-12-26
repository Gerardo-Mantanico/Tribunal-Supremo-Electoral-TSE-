package TSE.empadronamiento.platform.messaging;

/**
 * Publica un evento de negocio cuando la transacción en curso se confirma. Si la transacción se revierte, el
 * evento no existe. Debe llamarse dentro de una transacción.
 */
public interface EventPublisher {
    void publish(EventType type, Object data);
}
