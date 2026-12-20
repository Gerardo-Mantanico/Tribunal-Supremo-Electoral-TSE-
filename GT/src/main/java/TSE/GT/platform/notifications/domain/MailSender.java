package TSE.GT.platform.notifications.domain;

public interface MailSender {
    void send(String recipient, String subject, String body);
}
