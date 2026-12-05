package com.logops.coreservice.config;

import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.util.StringUtils;

@Configuration(proxyBeanMethods = false)
@Profile("prod")
public class ProductionDatabaseConfiguration {

    @Bean
    static BeanFactoryPostProcessor validateProductionDatabase(Environment environment) {
        return beanFactory -> {
            if (environment.acceptsProfiles(Profiles.of("dev", "test"))) {
                throw new IllegalStateException("Production cannot be combined with dev or test");
            }
            for (String name : new String[] {
                    "MINDOPS_DB_URL",
                    "MINDOPS_DB_USERNAME",
                    "MINDOPS_DB_PASSWORD",
                    "MINDOPS_FLYWAY_USERNAME",
                    "MINDOPS_FLYWAY_PASSWORD"
            }) {
                if (!StringUtils.hasText(environment.getProperty(name))) {
                    throw new IllegalStateException("Production requires a non-empty " + name);
                }
            }
            String applicationUser = environment.getProperty("MINDOPS_DB_USERNAME");
            String flywayUser = environment.getProperty("MINDOPS_FLYWAY_USERNAME");
            if (applicationUser.trim().equalsIgnoreCase(flywayUser.trim())) {
                throw new IllegalStateException(
                        "Production requires distinct application and Flyway database users");
            }
        };
    }
}
