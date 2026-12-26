package TSE.notificaciones.infrastructure.messaging;

import TSE.notificaciones.domain.Notification;
import TSE.notificaciones.domain.NotificationProcess;
import TSE.notificaciones.platform.messaging.EventEnvelope;
import TSE.notificaciones.platform.messaging.IdempotentEventConsumer;
import TSE.notificaciones.platform.messaging.MessagingTopology;
import TSE.notificaciones.usecases.registernotification.core.RegisterNotificationHandler;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Convierte en avisos RevisionResuelta (monolito) y EmpadronamientoConfirmado (empadronamiento). */
@Component
public class ProcedureEventsListener {
    static final String QUEUE = "notificaciones.tramites";

    private final IdempotentEventConsumer consumer;
    private final RegisterNotificationHandler handler;

    public ProcedureEventsListener(IdempotentEventConsumer consumer, RegisterNotificationHandler handler) {
        this.consumer = consumer;
        this.handler = handler;
    }

    @RabbitListener(queues = QUEUE)
    public void onMessage(Message message) {
        consumer.consume(message, event -> handler.execute(event.eventId(), contentOf(event)));
    }

    private Notification.Content contentOf(EventEnvelope event) {
        return switch (event.type()) {
            case "RevisionResuelta" -> review(consumer.data(event, ReviewResolved.class));
            case "EmpadronamientoConfirmado" -> registration(consumer.data(event, RegistrationConfirmed.class));
            default -> throw new IllegalArgumentException("Unsupported event type " + event.type());
        };
    }

    private static Notification.Content review(ReviewResolved data) {
        boolean party = data.process() == NotificationProcess.PARTIDO;
        String detail = data.reason() == null ? "." : ". Motivo: " + data.reason();
        return new Notification.Content(data.recipient(), data.process(), data.requestId(),
                (party ? "Resultado de revisión de partido " : "Resultado de revisión de candidatura de ")
                        + data.requestName(),
                (party ? "El partido " : "La candidatura de ") + data.requestName() + " cambió de "
                        + data.previousStatus() + " a " + data.newStatus() + detail,
                data.reason());
    }

    private static Notification.Content registration(RegistrationConfirmed data) {
        return new Notification.Content(data.email(), NotificationProcess.EMPADRONAMIENTO, data.registrationId(),
                "Empadronamiento confirmado",
                "Su empadronamiento para " + data.electionName() + " fue confirmado. Centro: " + data.centerCode()
                        + ", Mesa: " + data.tableCode() + ".",
                null);
    }

    record ReviewResolved(NotificationProcess process, UUID requestId, String requestName, String previousStatus,
                          String newStatus, String reason, String recipient) {
    }

    record RegistrationConfirmed(UUID registrationId, String electionName, String email, String tableCode,
                                 String centerCode) {
    }

    @Configuration(proxyBeanMethods = false)
    static class Topology {
        @Bean
        Declarables procedureEventsQueue() {
            return MessagingTopology.consumerQueue(QUEUE, "tramite.revision-resuelta", "empadronamiento.confirmado");
        }
    }
}
