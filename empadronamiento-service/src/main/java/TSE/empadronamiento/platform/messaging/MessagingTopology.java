package TSE.empadronamiento.platform.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarable;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;

import java.util.ArrayList;
import java.util.List;

/** Exchanges compartidos y forma única de declarar una cola con su cola de mensajes fallidos (DLQ). */
public final class MessagingTopology {
    public static final String EXCHANGE = "tse.eventos";
    public static final String DEAD_LETTER_EXCHANGE = "tse.eventos.dlx";

    private MessagingTopology() {
    }

    public static Declarables exchanges() {
        return new Declarables(events(), deadLetters());
    }

    public static Declarables consumerQueue(String name, String... routingKeys) {
        String deadLetterName = name + ".dlq";
        Queue queue = QueueBuilder.durable(name)
                .deadLetterExchange(DEAD_LETTER_EXCHANGE).deadLetterRoutingKey(deadLetterName).build();
        Queue deadLetterQueue = QueueBuilder.durable(deadLetterName).build();
        List<Declarable> declarables = new ArrayList<>(List.of(events(), deadLetters(), queue, deadLetterQueue,
                BindingBuilder.bind(deadLetterQueue).to(deadLetters()).with(deadLetterName)));
        for (String routingKey : routingKeys) {
            Binding binding = BindingBuilder.bind(queue).to(events()).with(routingKey);
            declarables.add(binding);
        }
        return new Declarables(declarables);
    }

    private static TopicExchange events() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    private static DirectExchange deadLetters() {
        return new DirectExchange(DEAD_LETTER_EXCHANGE, true, false);
    }
}
