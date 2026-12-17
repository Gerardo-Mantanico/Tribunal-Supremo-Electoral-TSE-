package TSE.GT.config;

import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.util.List;

@Configuration(proxyBeanMethods = false)
public class ModuleFlywayConfiguration {

    private static final List<String> MODULES = List.of(
            "identity",
            "renap",
            "elections",
            "venues",
            "parties",
            "candidacies",
            "registration",
            "voting",
            "results",
            "notifications",
            "files"
    );

    private final DataSource dataSource;
    private final boolean enabled;

    public ModuleFlywayConfiguration(
            DataSource dataSource,
            @Value("${app.flyway.enabled:true}") boolean enabled
    ) {
        this.dataSource = dataSource;
        this.enabled = enabled;
    }

    @Configuration(proxyBeanMethods = false)
    static class MigrationOrderingConfiguration {

        @org.springframework.context.annotation.Bean
        static BeanFactoryPostProcessor migrationBeforeJpa() {
            return beanFactory -> {
                if (beanFactory.containsBeanDefinition("entityManagerFactory")) {
                    BeanDefinition entityManager = beanFactory.getBeanDefinition("entityManagerFactory");
                    entityManager.setDependsOn("moduleFlywayMigration");
                }
            };
        }
    }

    @org.springframework.context.annotation.Bean(name = "moduleFlywayMigration")
    public Object migrateConfiguredModules() {
        if (enabled) {
            migrateModules();
        }

        return new Object();
    }

    private void migrateModules() {
        for (String module : MODULES) {
            Flyway.configure()
                    .dataSource(dataSource)
                    .locations("classpath:db/migration/" + module)
                    .schemas(module)
                    .defaultSchema(module)
                    .table("flyway_history_" + module)
                    .createSchemas(true)
                    .load()
                    .migrate();
        }
    }
}
