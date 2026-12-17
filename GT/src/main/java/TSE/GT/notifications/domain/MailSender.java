package TSE.GT.notifications.domain;

public interface MailSender {
    void send(String recipient, String subject, String body);
}
