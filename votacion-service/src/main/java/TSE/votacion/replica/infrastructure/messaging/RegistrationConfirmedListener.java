package TSE.votacion.replica.infrastructure.messaging;

import TSE.votacion.platform.messaging.IdempotentEventConsumer;
import TSE.votacion.platform.messaging.MessagingTopology;
import TSE.votacion.replica.domain.Voter;
import TSE.votacion.replica.usecases.registervoter.core.RegisterVoterHandler;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/** Mantiene el padrón local con lo que confirma empadronamiento. Del evento se descarta el correo. */
@Component
public class RegistrationConfirmedListener {
    static final String QUEUE = "votacion.empadronamientos";

    private final IdempotentEventConsumer consumer;
    private final RegisterVoterHandler handler;

    public RegistrationConfirmedListener(IdempotentEventConsumer consumer, RegisterVoterHandler handler) {
        this.consumer = consumer;
        this.handler = handler;
    }

    @RabbitListener(queues = QUEUE)
    public void onMessage(Message message) {
        consumer.consume(message, event -> {
            Confirmed data = consumer.data(event, Confirmed.class);
            handler.execute(new Voter(data.electionId(), data.citizenCui(), data.tableId(), data.centerId(),
                    data.departmentCode(), data.municipalityCode(), data.registeredAt()));
        });
    }

    record Confirmed(UUID electionId, String citizenCui, UUID tableId, UUID centerId, String departmentCode,
                     String municipalityCode, Instant registeredAt) {
    }

    @Configuration(proxyBeanMethods = false)
    static class Topology {
        @Bean
        Declarables registrationEventsQueue() {
            return MessagingTopology.consumerQueue(QUEUE, "empadronamiento.confirmado");
        }
    }
}
