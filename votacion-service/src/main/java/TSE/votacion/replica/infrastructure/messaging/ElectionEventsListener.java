package TSE.votacion.replica.infrastructure.messaging;

import TSE.votacion.platform.messaging.EventEnvelope;
import TSE.votacion.platform.messaging.IdempotentEventConsumer;
import TSE.votacion.platform.messaging.MessagingTopology;
import TSE.votacion.replica.core.moduleapi.BallotApi.BallotEntry;
import TSE.votacion.replica.domain.ElectionCatalog;
import TSE.votacion.replica.domain.ReplicatedElection;
import TSE.votacion.replica.usecases.closeelection.core.CloseElectionHandler;
import TSE.votacion.replica.usecases.importelection.core.ImportElectionHandler;
import TSE.votacion.replica.usecases.openelection.core.OpenElectionHandler;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Ciclo de vida de la elección, que publica el monolito. El orden importa: un solo consumidor activo. */
@Component
public class ElectionEventsListener {
    static final String QUEUE = "votacion.elecciones";

    private final IdempotentEventConsumer consumer;
    private final ImportElectionHandler importElection;
    private final OpenElectionHandler openElection;
    private final CloseElectionHandler closeElection;

    public ElectionEventsListener(IdempotentEventConsumer consumer, ImportElectionHandler importElection,
                                  OpenElectionHandler openElection, CloseElectionHandler closeElection) {
        this.consumer = consumer;
        this.importElection = importElection;
        this.openElection = openElection;
        this.closeElection = closeElection;
    }

    @RabbitListener(queues = QUEUE, concurrency = "1")
    public void onMessage(Message message) {
        consumer.consume(message, this::apply);
    }

    private void apply(EventEnvelope event) {
        switch (event.type()) {
            case "EleccionProgramada" -> {
                Scheduled data = consumer.data(event, Scheduled.class);
                importElection.execute(data.election(), data.catalog());
            }
            case "EleccionAbierta" -> {
                Opened data = consumer.data(event, Opened.class);
                openElection.execute(data.electionId(), data.openedAt());
            }
            case "EleccionCerrada" -> {
                Closed data = consumer.data(event, Closed.class);
                closeElection.execute(data.electionId(), data.closedAt());
            }
            default -> throw new IllegalArgumentException("Unexpected event type: " + event.type());
        }
    }

    record Scheduled(UUID electionId, String code, String name, Instant registrationDeadline, Instant votingStart,
                     Instant votingEnd, List<Municipality> municipalities, List<BallotEntry> ballot) {
        ReplicatedElection election() {
            return ReplicatedElection.scheduled(electionId, code, name, registrationDeadline, votingStart, votingEnd);
        }

        ElectionCatalog catalog() {
            Map<String, String> departments = municipalities.stream()
                    .collect(Collectors.toMap(Municipality::code, Municipality::departmentCode));
            return new ElectionCatalog(departments, ballot);
        }
    }

    record Municipality(String code, String departmentCode) {
    }

    record Opened(UUID electionId, Instant openedAt) {
    }

    record Closed(UUID electionId, Instant closedAt) {
    }

    @Configuration(proxyBeanMethods = false)
    static class Topology {
        @Bean
        Declarables electionEventsQueue() {
            Declarables declarables = MessagingTopology.consumerQueue(QUEUE, "eleccion.programada",
                    "eleccion.abierta", "eleccion.cerrada");
            // Con varias instancias del servicio, RabbitMQ entrega solo a una y así conserva el orden.
            declarables.getDeclarablesByType(Queue.class).stream().filter(queue -> queue.getName().equals(QUEUE))
                    .forEach(queue -> queue.addArgument("x-single-active-consumer", true));
            return declarables;
        }
    }
}
