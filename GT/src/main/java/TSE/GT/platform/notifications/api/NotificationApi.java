package TSE.GT.platform.notifications.api;

public interface NotificationApi {
    void notify(NotificationCommand command);

    record NotificationCommand(String recipient, String process, String subject, String body, String reason) {
    }
}
