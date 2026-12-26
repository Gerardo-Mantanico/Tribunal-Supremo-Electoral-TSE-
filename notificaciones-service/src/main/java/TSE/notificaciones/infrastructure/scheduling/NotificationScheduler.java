package TSE.notificaciones.infrastructure.scheduling;

import TSE.notificaciones.domain.RetryPolicy;
import TSE.notificaciones.usecases.dispatchnotifications.core.DispatchNotificationsHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class NotificationScheduler {
    private final DispatchNotificationsHandler handler;

    public NotificationScheduler(DispatchNotificationsHandler handler) {
        this.handler = handler;
    }

    @Scheduled(fixedDelayString = "${notifications.dispatch-interval-ms:1000}")
    void dispatch() {
        handler.execute();
    }

    @Configuration(proxyBeanMethods = false)
    static class Policy {
        @Bean
        RetryPolicy retryPolicy(@Value("${notifications.max-attempts:5}") int maxAttempts,
                                @Value("${notifications.initial-backoff:2s}") Duration initialBackoff,
                                @Value("${notifications.backoff-multiplier:2}") double multiplier) {
            return new RetryPolicy(maxAttempts, initialBackoff, multiplier);
        }
    }
}
