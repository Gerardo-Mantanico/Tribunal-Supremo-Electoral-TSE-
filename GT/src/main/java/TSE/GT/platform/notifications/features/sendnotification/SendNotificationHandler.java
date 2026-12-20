package TSE.GT.platform.notifications.features.sendnotification;

import TSE.GT.platform.notifications.api.NotificationApi;
import TSE.GT.platform.notifications.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.util.UUID;

@Service
public class SendNotificationHandler implements NotificationApi {
    private final NotificationRepository repository;
    private final MailSender mailSender;
    public SendNotificationHandler(NotificationRepository repository, MailSender mailSender) { this.repository=repository; this.mailSender=mailSender; }
    @Transactional public Notification send(String recipient,String process,UUID processRef,String subject,String body,String reason) {
        Notification n=new Notification(UUID.randomUUID(),recipient,process,processRef,subject,body,reason,NotificationStatus.PENDIENTE,0,null,Instant.now(),null);
        try { mailSender.send(recipient,subject,body); return repository.save(new Notification(n.id(),n.recipient(),n.process(),n.processRef(),n.subject(),n.body(),n.reason(),NotificationStatus.ENVIADA,1,null,n.createdAt(),Instant.now())); }
        catch (RuntimeException ex) { return repository.save(new Notification(n.id(),n.recipient(),n.process(),n.processRef(),n.subject(),n.body(),n.reason(),NotificationStatus.FALLIDA,1,ex.getMessage(),n.createdAt(),null)); }
    }

    @Override
    @Transactional
    public void notify(NotificationCommand command) {
        send(command.recipient(), command.process(), null, command.subject(), command.body(), command.reason());
    }
}
