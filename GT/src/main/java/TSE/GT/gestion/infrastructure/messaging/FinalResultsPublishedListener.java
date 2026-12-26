package TSE.GT.gestion.infrastructure.messaging;

import TSE.GT.gestion.usecases.elections.markpublished.core.MarkElectionPublishedHandler;
import TSE.GT.platform.messaging.IdempotentEventConsumer;
import TSE.GT.platform.messaging.MessagingTopology;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Consume ResultadosDefinitivosPublicados, que publica votación. */
@Component
public class FinalResultsPublishedListener {
    static final String QUEUE = "monolito.resultados";

    private final IdempotentEventConsumer consumer;
    private final MarkElectionPublishedHandler handler;

    public FinalResultsPublishedListener(IdempotentEventConsumer consumer, MarkElectionPublishedHandler handler) {
        this.consumer = consumer;
        this.handler = handler;
    }

    @RabbitListener(queues = QUEUE)
    public void onMessage(Message message) {
        consumer.consume(message, event -> handler.execute(consumer.data(event, FinalResults.class).electionId()));
    }

    record FinalResults(UUID electionId) {
    }

    @Configuration(proxyBeanMethods = false)
    static class Topology {
        @Bean
        Declarables finalResultsQueue() {
            return MessagingTopology.consumerQueue(QUEUE, "resultados.definitivos-publicados");
        }
    }
}
