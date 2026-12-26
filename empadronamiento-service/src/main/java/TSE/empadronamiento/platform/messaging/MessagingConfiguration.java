package TSE.empadronamiento.platform.messaging;

import org.springframework.amqp.core.Declarables;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
public class MessagingConfiguration {
    @Bean
    Declarables eventExchanges() {
        return MessagingTopology.exchanges();
    }
}
