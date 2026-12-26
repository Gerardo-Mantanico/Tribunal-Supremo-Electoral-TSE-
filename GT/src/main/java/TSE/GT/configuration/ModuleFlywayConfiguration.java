package TSE.GT.configuration;

import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import javax.sql.DataSource;
import java.util.ArrayList;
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
            "files",
            "messaging"
    );

    private final DataSource dataSource;
    private final boolean enabled;
    private final boolean demo;
    private final boolean demoFixtures;

    public ModuleFlywayConfiguration(
            DataSource dataSource,
            @Value("${app.flyway.enabled:true}") boolean enabled,
            @Value("${app.flyway.demo:false}") boolean demo,
            @Value("${app.flyway.demo-fixtures:true}") boolean demoFixtures
    ) {
        this.dataSource = dataSource;
        this.enabled = enabled;
        this.demo = demo;
        this.demoFixtures = demoFixtures;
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
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        for (String module : MODULES) {
            List<String> locations = new ArrayList<>();
            locations.add("classpath:db/migration/" + module);
            if (demo && (demoFixtures || "identity".equals(module))) {
                if (resolver.getResource("classpath:db/demo/" + module).exists()) {
                    locations.add("classpath:db/demo/" + module);
                }
            }
            Flyway.configure()
                    .dataSource(dataSource)
                    .locations(locations.toArray(String[]::new))
                    .schemas(module)
                    .defaultSchema(module)
                    .table("flyway_history_" + module)
                    .createSchemas(true)
                    // Las semillas demo usan versiones altas (V1000+) y no deben impedir migraciones nuevas.
                    .outOfOrder(demo)
                    .load()
                    .migrate();
        }
    }
}
