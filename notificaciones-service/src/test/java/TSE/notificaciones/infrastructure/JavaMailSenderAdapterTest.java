package TSE.notificaciones.infrastructure;

import TSE.notificaciones.infrastructure.mail.JavaMailSenderAdapter;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class JavaMailSenderAdapterTest {
    @Test
    void buildsThePlainTextMessage() {
        JavaMailSender sender = mock(JavaMailSender.class);
        new JavaMailSenderAdapter(sender, "no-reply@tse.local").send("a@b.gt", "Asunto", "Cuerpo");

        ArgumentCaptor<SimpleMailMessage> message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender).send(message.capture());
        assertThat(message.getValue().getFrom()).isEqualTo("no-reply@tse.local");
        assertThat(message.getValue().getTo()).containsExactly("a@b.gt");
        assertThat(message.getValue().getText()).isEqualTo("Cuerpo");
    }
}
