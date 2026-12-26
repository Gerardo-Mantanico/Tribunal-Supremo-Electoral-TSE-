package TSE.votacion;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class VotacionApplication {
    public static void main(String[] args) {
        SpringApplication.run(VotacionApplication.class, args);
    }
}
