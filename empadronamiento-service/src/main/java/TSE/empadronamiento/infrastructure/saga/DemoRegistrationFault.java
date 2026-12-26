package TSE.empadronamiento.infrastructure.saga;

import TSE.empadronamiento.core.port.out.RegistrationFault;
import TSE.empadronamiento.domain.Cui;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Solo en el perfil demo: el CUI reservado siempre falla después de reservar, y así se ve la compensación. */
@Component
@Profile("demo")
public class DemoRegistrationFault implements RegistrationFault {
    private final String failingCui;

    public DemoRegistrationFault(@Value("${demo.saga.failing-cui:2000000000099}") String failingCui) {
        this.failingCui = failingCui;
    }

    @Override
    public void beforeRegistering(Cui citizen) {
        if (citizen.value().equals(failingCui)) {
            throw new IllegalStateException("Fallo provocado por el perfil demo antes de escribir el padrón");
        }
    }
}
