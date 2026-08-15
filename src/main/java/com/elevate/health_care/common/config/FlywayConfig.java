package com.elevate.health_care.common.config;

import jakarta.persistence.EntityManagerFactory;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Explicit Flyway configuration ensuring database migrations run and complete before
 * Hibernate validates the schema at boot ({@code spring.jpa.hibernate.ddl-auto=validate}).
 */
@Configuration
@ConditionalOnProperty(name = "spring.flyway.enabled", havingValue = "true", matchIfMissing = true)
public class FlywayConfig {

    private static final Logger log = LoggerFactory.getLogger(FlywayConfig.class);

    @Value("${spring.flyway.baseline-on-migrate:true}")
    private boolean baselineOnMigrate;

    @Value("${spring.flyway.baseline-version:1}")
    private String baselineVersion;

    @Value("${spring.flyway.locations:classpath:db/migration,classpath:db/migration/{vendor}}")
    private String[] locations;

    @Bean
    public Flyway flyway(DataSource dataSource) {
        String vendor = "postgresql";
        try (var connection = dataSource.getConnection()) {
            String dbName = connection.getMetaData().getDatabaseProductName().toLowerCase();
            if (dbName.contains("h2")) {
                vendor = "h2";
            }
        } catch (Exception e) {
            log.warn("Could not determine database vendor, defaulting to postgresql", e);
        }

        String[] activeLocations = new String[] {
                "classpath:db/migration/common",
                "classpath:db/migration/" + vendor
        };

        log.info("Running Flyway migration for vendor={} with locations={}", vendor, activeLocations);
        Flyway flyway = Flyway.configure()
                .dataSource(dataSource)
                .baselineOnMigrate(baselineOnMigrate)
                .baselineVersion(baselineVersion)
                .locations(activeLocations)
                .load();
        flyway.migrate();
        return flyway;
    }

    @Bean
    public static BeanFactoryPostProcessor flywayDependsOnPostProcessor() {
        return beanFactory -> {
            for (String name : beanFactory.getBeanNamesForType(EntityManagerFactory.class, true, false)) {
                var bd = beanFactory.getBeanDefinition(name);
                String[] dependsOn = bd.getDependsOn();
                if (dependsOn == null) {
                    bd.setDependsOn("flyway");
                } else {
                    String[] newDependsOn = new String[dependsOn.length + 1];
                    System.arraycopy(dependsOn, 0, newDependsOn, 0, dependsOn.length);
                    newDependsOn[dependsOn.length] = "flyway";
                    bd.setDependsOn(newDependsOn);
                }
            }
        };
    }
}
