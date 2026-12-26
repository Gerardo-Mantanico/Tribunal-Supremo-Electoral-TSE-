package TSE.empadronamiento.platform.messaging;

/** Nombre, versión y clave de enrutamiento con que un evento se publica en el exchange {@code tse.eventos}. */
public record EventType(String name, int version, String routingKey) {
}
