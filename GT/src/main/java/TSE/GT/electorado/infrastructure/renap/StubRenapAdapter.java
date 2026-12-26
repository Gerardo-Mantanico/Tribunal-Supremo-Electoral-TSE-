package TSE.GT.electorado.infrastructure.renap;

import TSE.GT.electorado.core.moduleapi.CitizenRegistry;
import TSE.GT.electorado.core.moduleapi.RenapException;
import TSE.GT.electorado.core.port.out.TerritoryCatalogSource;
import TSE.GT.electorado.domain.Department;
import TSE.GT.electorado.domain.Municipality;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * RENAP simulado, solo en el perfil demo y con {@code demo.renap.mode=stub}: permite demostrar el sistema sin
 * credenciales. Conoce los CUI ficticios 20000000000NN de las semillas; algunos provocan casos negativos.
 */
@Component
@Profile("demo")
@ConditionalOnProperty(name = "demo.renap.mode", havingValue = "stub")
public class StubRenapAdapter implements CitizenRegistry, TerritoryCatalogSource {
    private static final String PREFIX = "20000000000";
    private static final int DISABLED = 90;
    private static final int UNDERAGE = 91;
    private static final int REGISTRY_DOWN = 98;

    private static final List<Department> DEPARTMENTS =
            List.of(new Department("01", "Guatemala"), new Department("02", "El Progreso"));
    private static final List<Municipality> MUNICIPALITIES = List.of(new Municipality("0101", "Guatemala", "01"),
            new Municipality("0102", "Santa Catarina Pinula", "01"), new Municipality("0201", "Guastatoya", "02"));

    @Override
    public Optional<Citizen> findByCui(String cui) {
        if (!cui.startsWith(PREFIX)) {
            return Optional.empty();
        }
        int number = Integer.parseInt(cui.substring(PREFIX.length()));
        if (number == REGISTRY_DOWN) {
            throw new RenapException(503, "RENAP simulado: servicio no disponible para este CUI");
        }
        Municipality home = MUNICIPALITIES.get(number >= 21 && number <= 35 ? 1 : number >= 36 && number <= 50 ? 2 : 0);
        LocalDate birthDate = number == UNDERAGE ? LocalDate.of(2015, 1, 1) : LocalDate.of(1990, 1, 1);
        return Optional.of(new Citizen(cui, birthDate, number != DISABLED, home.departmentCode(), home.code()));
    }

    @Override
    public List<Department> departments() {
        return DEPARTMENTS;
    }

    @Override
    public List<Municipality> municipalities() {
        return MUNICIPALITIES;
    }

    @Override
    public Optional<Municipality> municipality(String code) {
        return MUNICIPALITIES.stream().filter(municipality -> municipality.code().equals(code)).findFirst();
    }

    @Override
    public Optional<Department> department(String code) {
        return DEPARTMENTS.stream().filter(department -> department.code().equals(code)).findFirst();
    }
}
