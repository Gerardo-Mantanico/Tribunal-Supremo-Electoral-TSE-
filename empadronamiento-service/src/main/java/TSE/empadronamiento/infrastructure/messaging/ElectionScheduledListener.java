package TSE.empadronamiento.infrastructure.messaging;

import TSE.empadronamiento.domain.RegistrationElection;
import TSE.empadronamiento.platform.messaging.IdempotentEventConsumer;
import TSE.empadronamiento.platform.messaging.MessagingTopology;
import TSE.empadronamiento.usecases.importelection.core.ImportElectionHandler;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/** Consume EleccionProgramada, que publica el monolito. */
@Component
public class ElectionScheduledListener {
    static final String QUEUE = "empadronamiento.elecciones";

    private final IdempotentEventConsumer consumer;
    private final ImportElectionHandler handler;

    public ElectionScheduledListener(IdempotentEventConsumer consumer, ImportElectionHandler handler) {
        this.consumer = consumer;
        this.handler = handler;
    }

    @RabbitListener(queues = QUEUE)
    public void onMessage(Message message) {
        consumer.consume(message, event -> {
            ScheduledElection data = consumer.data(event, ScheduledElection.class);
            handler.execute(new RegistrationElection(data.electionId(), data.code(), data.name(),
                    data.registrationDeadline(), data.votingStart(), data.votingEnd()));
        });
    }

    record ScheduledElection(UUID electionId, String code, String name, Instant registrationDeadline,
                             Instant votingStart, Instant votingEnd) {
    }

    @Configuration(proxyBeanMethods = false)
    static class Topology {
        @Bean
        Declarables scheduledElectionsQueue() {
            return MessagingTopology.consumerQueue(QUEUE, "eleccion.programada");
        }
    }
}
