package TSE.empadronamiento.configuration;

import TSE.empadronamiento.domain.CitizenEligibilityPolicy;
import TSE.empadronamiento.domain.EligibilityPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration(proxyBeanMethods = false)
public class RegistrationConfiguration {
    @Bean
    EligibilityPolicy eligibilityPolicy() {
        return new CitizenEligibilityPolicy();
    }

    @Bean(destroyMethod = "shutdown")
    ExecutorService sagaExecutor() {
        return Executors.newThreadPerTaskExecutor(Thread.ofVirtual().name("saga-", 0).factory());
    }
}
