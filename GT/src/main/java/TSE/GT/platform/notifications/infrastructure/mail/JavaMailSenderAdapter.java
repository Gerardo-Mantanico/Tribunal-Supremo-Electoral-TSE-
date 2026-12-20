package TSE.GT.platform.notifications.infrastructure.mail;

import TSE.GT.platform.notifications.domain.MailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class JavaMailSenderAdapter implements MailSender {
    private final JavaMailSender sender;
    public JavaMailSenderAdapter(JavaMailSender sender) { this.sender=sender; }
    public void send(String recipient,String subject,String body) { SimpleMailMessage message=new SimpleMailMessage(); message.setTo(recipient); message.setSubject(subject); message.setText(body); sender.send(message); }
}
