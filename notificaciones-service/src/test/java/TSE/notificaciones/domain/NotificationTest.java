package TSE.notificaciones.domain;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NotificationTest {
    private static final Instant NOW = Instant.parse("2026-12-26T12:00:00Z");
    private static final Duration LEASE = Duration.ofSeconds(60);
    private static final RetryPolicy POLICY = new RetryPolicy(3, Duration.ofSeconds(2), 2);

    @Test
    void isSentOnce() {
        Notification notification = pending("Asunto");
        notification.startAttempt(NOW, LEASE);
        notification.sent(NOW.plusSeconds(1));

        assertThat(notification.status()).isEqualTo(NotificationStatus.ENVIADA);
        assertThat(notification.snapshot().sentAt()).isEqualTo(NOW.plusSeconds(1));
        assertThatThrownBy(() -> notification.startAttempt(NOW, LEASE)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> notification.attemptFailed("x", POLICY, NOW))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void waitsLongerAfterEachFailureUntilItGivesUp() {
        Notification notification = pending("Asunto");
        Instant now = NOW;
        for (long expectedWait : new long[]{2, 4}) {
            notification.startAttempt(now, LEASE);
            notification.attemptFailed("SMTP caído", POLICY, now);
            assertThat(notification.status()).isEqualTo(NotificationStatus.PENDIENTE);
            Instant next = notification.snapshot().nextAttemptAt();
            assertThat(next).isEqualTo(now.plusSeconds(expectedWait));
            assertThatThrownBy(() -> notification.startAttempt(next.minusMillis(1), LEASE))
                    .isInstanceOf(IllegalStateException.class);
            now = next;
        }
        notification.startAttempt(now, LEASE);
        notification.attemptFailed(null, POLICY, now);

        assertThat(notification.status()).isEqualTo(NotificationStatus.FALLIDA);
        assertThat(notification.attempts()).isEqualTo(3);
        assertThat(notification.snapshot().error()).isEqualTo("Error desconocido");
        assertThat(notification.snapshot().nextAttemptAt()).isNull();
    }

    @Test
    void anAttemptMustStartBeforeItsResult() {
        assertThatThrownBy(() -> pending("Asunto").sent(NOW)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void validatesContentAndPolicy() {
        assertThat(pending("Partido\r\nBcc: otro@x.gt").snapshot().subject()).doesNotContain("\r", "\n");
        assertThatThrownBy(() -> new Notification.Content(" ", NotificationProcess.PARTIDO, null, "s", "b", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RetryPolicy(0, Duration.ZERO, 2)).isInstanceOf(IllegalArgumentException.class);
        assertThat(POLICY.backoffAfter(60)).isEqualTo(Duration.ofHours(1));
    }

    private static Notification pending(String subject) {
        return Notification.pending(UUID.randomUUID(), "traza-0001", new Notification.Content("a@b.gt",
                NotificationProcess.PARTIDO, UUID.randomUUID(), subject, "Cuerpo", null), NOW);
    }
}
