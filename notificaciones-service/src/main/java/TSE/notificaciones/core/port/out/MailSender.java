package TSE.notificaciones.core.port.out;

public interface MailSender {
    void send(String recipient, String subject, String body);
}
