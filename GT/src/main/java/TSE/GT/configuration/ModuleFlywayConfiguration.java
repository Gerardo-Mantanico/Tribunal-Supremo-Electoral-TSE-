package TSE.GT.configuration;

import org.flywaydb.core.Flyway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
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
            "registration",
            "voting",
            "results",
            "notifications",
            "files"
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
                try {
                    Resource[] demoResources = resolver.getResources("classpath:db/demo/" + module + "/*.sql");
                    if (demoResources.length > 0) {
                        locations.add("classpath:db/demo/" + module);
                    }
                } catch (java.io.IOException exception) {
                    throw new IllegalStateException("Could not inspect demo migrations for " + module, exception);
                }
            }
            Flyway.configure()
                    .dataSource(dataSource)
                    .locations(locations.toArray(String[]::new))
                    .schemas(module)
                    .defaultSchema(module)
                    .table("flyway_history_" + module)
                    .createSchemas(true)
                    .load()
                    .migrate();
        }
    }
}
